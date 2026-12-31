"""Series and permanent album numbers of the regional catalogues.

The rules are in docs/ui_architecture.md, section 6.2. A number is given once and stays with its
species, also after the species leaves the catalogue, so it is never given to another one.
"""

from __future__ import annotations

try:
    from .catalogue_content import fail, require_schema, required_string
except ImportError:  # Direct `python tools/generate_catalogues.py` usage.
    from catalogue_content import fail, require_schema, required_string


SERIES_GROUPS = {"birds", "mammals", "reptiles", "amphibians", "fish", "invertebrates"}


def validate_series(document: dict) -> list[dict]:
    require_schema(document, "series")
    keys: set[str] = set()
    members: set[tuple[str, str]] = set()
    for row in document.get("series", []):
        key = required_string(row, "key", "every series")
        if key in keys:
            fail(f"duplicate series {key}")
        keys.add(key)
        if row.get("group") not in SERIES_GROUPS:
            fail(f"series {key} has an unknown group")
        for locale in ("ca", "en"):
            required_string(row.get("names", {}), locale, f"series {key} names")
        for level in ("families", "orders", "classes"):
            for name in row.get(level, []):
                if (level, name) in members:
                    fail(f"{name} belongs to more than one series")
                members.add((level, name))
    if not keys:
        fail("at least one series is required")
    return document["series"]


def series_of(taxonomy: dict, series: list[dict]) -> str:
    """The series of a species: by family, or else by order, or else by class."""
    for level, rank in (("families", "family"), ("orders", "order"), ("classes", "class")):
        for row in series:
            if taxonomy.get(rank) in row.get(level, []):
                return row["key"]
    fail(f"no series for {taxonomy}")


def assign_numbers(
    numbers: dict[int, int],
    catalogue_ids: list[int],
    taxa: dict[int, dict],
    series: list[dict],
    changes: dict[int, int],
) -> dict[int, int]:
    """Give the next free numbers to species that have none. No other number changes."""
    result = dict(numbers)
    catalogue = set(catalogue_ids)
    for previous, accepted in changes.items():  # A renamed species keeps its number.
        if previous in result and previous not in catalogue and accepted in catalogue and accepted not in result:
            result[accepted] = result.pop(previous)
    positions = {row["key"]: position for position, row in enumerate(series)}

    def relatives_together(taxon_id: int) -> tuple:
        taxonomy = taxa[taxon_id]["taxonomy"]
        return (
            positions[series_of(taxonomy, series)],
            taxonomy.get("order") or "",
            taxonomy.get("family") or "",
            taxa[taxon_id]["scientific_name"],
            taxon_id,
        )

    next_number = max(result.values(), default=0) + 1
    new = sorted(catalogue - set(result), key=relatives_together)
    result.update((taxon_id, number) for number, taxon_id in enumerate(new, start=next_number))
    return result


def read_numbers(document: dict, region: str) -> dict[int, int]:
    require_schema(document, f"{region} album numbers")
    if document.get("region") != region:
        fail(f"{region} album numbers name another region")
    return {int(taxon_id): number for taxon_id, number in document.get("numbers", {}).items()}


def check_numbers(
    region: str,
    numbers: dict[int, int],
    catalogue_ids: set[int],
    excluded_ids: set[int],
    published: dict[int, int],
    changes: dict[int, int],
) -> None:
    """Fail if a number is repeated, missing, changed or reused, or if a species just disappeared."""
    if len(set(numbers.values())) != len(numbers):
        fail(f"{region} has a repeated album number")
    if set(numbers.values()) != set(range(1, len(numbers) + 1)):
        fail(f"{region} album numbers have a gap; a retired number must stay in the file")
    if unnumbered := sorted(catalogue_ids - set(numbers)):
        fail(f"{region} species without an album number: {unnumbered}")
    if excluded := sorted(catalogue_ids & excluded_ids):
        fail(f"{region} still contains species listed in candidate_exclusions.yaml: {excluded}")
    if vanished := sorted(set(numbers) - catalogue_ids - excluded_ids):
        fail(f"{region} species left without being listed in candidate_exclusions.yaml: {vanished}")
    # Every published number must still belong to the same species. Numbers are unique, so this
    # also means that none of them was reused.
    moved = sorted(
        taxon_id for taxon_id, number in published.items()
        if number not in (numbers.get(taxon_id), numbers.get(changes.get(taxon_id)))
    )
    if moved:
        fail(f"{region} published album numbers changed or were lost for: {moved}")
