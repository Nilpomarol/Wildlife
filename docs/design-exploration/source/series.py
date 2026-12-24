# (key, ca, en, class glyph)
SER=[('anec','Ànecs, oques i cignes','Ducks, geese and swans','birds'),('rapd','Rapinyaires diürnes','Birds of prey','birds'),('noct','Ducs, òlibes i enganyapastors','Owls and nightjars','birds'),
('garsa','Garses, cigonyes i flamencs','Herons, storks and flamingos','birds'),('grua','Grues, polles d’aigua i pioques','Cranes, rails and bustards','birds'),('limi','Limícoles','Waders','birds'),('gavi','Gavines i xatracs','Gulls and terns','birds'),
('mari','Aus marines i cabussons','Seabirds and grebes','birds'),('perd','Perdius, coloms i gangues','Partridges, pigeons and sandgrouse','birds'),('blau','Blauets, abellerols i picots','Kingfishers, bee-eaters and woodpeckers','birds'),
('cucu','Cucuts, cotorres i turacs','Cuckoos, parrots and turacos','birds'),('falc','Falciots i colibrís','Swifts and hummingbirds','birds'),('corb','Corbs, garses i botxins','Crows and shrikes','birds'),('oren','Orenetes, aloses i cueretes','Swallows, larks and wagtails','birds'),
('mall','Mallerengues, raspinells i afins','Tits, treecreepers and allies','birds'),('tord','Tords, pit-rojos i papamosques','Thrushes and flycatchers','birds'),('tall','Tallarols i boscarles','Warblers','birds'),('pins','Pinsans, gratapalles i pardals','Finches, buntings and sparrows','birds'),
('cant','Altres ocells cantaires','Other songbirds','birds'),('avx','Altres ocells','Other birds','birds'),
('carn','Carnívors','Carnivores','mammals'),('ungu','Ungulats i elefants','Hoofed mammals and elephants','mammals'),('prim','Primats','Primates','mammals'),('rose','Rosegadors, conills i llebres','Rodents, rabbits and hares','mammals'),('ratp','Ratpenats','Bats','mammals'),('eric','Eriçons, musaranyes i afins','Hedgehogs, shrews and allies','mammals'),('cete','Mamífers marins','Marine mammals','mammals'),
('tort','Tortugues i cocodrils','Turtles and crocodiles','reptiles'),('llan','Llangardaixos i dragons','Lizards and geckos','reptiles'),('serp','Serps','Snakes','reptiles'),
('sala','Salamandres i tritons','Salamanders and newts','amphibians'),('gran','Granotes i gripaus','Frogs and toads','amphibians'),
('riu','Peixos de riu i llac','Freshwater fish','fish'),('bavo','Bavoses, gòbits i cavallets','Blennies, gobies and seahorses','fish'),('roca','Peixos de roca i escull','Rock and reef fish','fish'),('alta','Altres peixos de mar','Other sea fish','fish')]
O={'Anseriformes':'anec','Accipitriformes':'rapd','Falconiformes':'rapd','Cathartiformes':'rapd','Strigiformes':'noct','Caprimulgiformes':'noct','Nyctibiiformes':'noct','Pelecaniformes':'garsa','Ciconiiformes':'garsa','Phoenicopteriformes':'garsa','Gruiformes':'grua','Otidiformes':'grua','Procellariiformes':'mari','Suliformes':'mari','Gaviiformes':'mari','Podicipediformes':'mari','Phaethontiformes':'mari','Galliformes':'perd','Columbiformes':'perd','Pterocliformes':'perd','Coraciiformes':'blau','Bucerotiformes':'blau','Piciformes':'blau','Trogoniformes':'blau','Cuculiformes':'cucu','Psittaciformes':'cucu','Musophagiformes':'cucu','Coliiformes':'cucu','Apodiformes':'falc','Struthioniformes':'grua',
'Perissodactyla':'ungu','Proboscidea':'ungu','Hyracoidea':'ungu','Primates':'prim','Rodentia':'rose','Lagomorpha':'rose','Chiroptera':'ratp','Eulipotyphla':'eric','Macroscelidea':'eric','Didelphimorphia':'eric','Testudines':'tort','Crocodylia':'tort','Caudata':'sala','Anura':'gran','Gymnophiona':'gran',
'Cypriniformes':'riu','Salmoniformes':'riu','Siluriformes':'riu','Cichliformes':'riu','Cyprinodontiformes':'riu','Blenniiformes':'bavo','Gobiiformes':'bavo','Syngnathiformes':'bavo','Acanthuriformes':'roca','Labriformes':'roca','Perciformes':'roca','Tetraodontiformes':'roca','Centrarchiformes':'roca','Beryciformes':'roca'}
F={}
for k,v in {'corb':'Corvidae Laniidae Oriolidae Vireonidae Dicruridae Malaconotidae','oren':'Hirundinidae Motacillidae Alaudidae','mall':'Paridae Aegithalidae Sittidae Certhiidae Troglodytidae Regulidae Remizidae Panuridae Tichodromidae','tord':'Muscicapidae Turdidae Cinclidae Sturnidae Prunellidae Mimidae Buphagidae','tall':'Sylviidae Phylloscopidae Acrocephalidae Locustellidae Cisticolidae Parulidae Scotocercidae Cettiidae','pins':'Fringillidae Emberizidae Passeridae Ploceidae Estrildidae Viduidae Passerellidae Thraupidae Icteridae Cardinalidae',
'gavi':'Laridae Stercorariidae Alcidae','cete':'Phocidae Delphinidae Balaenopteridae Physeteridae Ziphiidae Phocoenidae Kogiidae Balaenidae Trichechidae Dugongidae Otariidae Eschrichtiidae','serp':'Colubridae Viperidae Natricidae Lamprophiidae Psammophiidae Boidae Pythonidae Elapidae Typhlopidae Leptotyphlopidae Tropidophiidae Dipsadidae Atractaspididae Pseudoxyrhophiidae Erycidae Pseudaspididae Prosymnidae'}.items():
  for f in v.split(): F[f]=k
def ser(j):
  c,o,f=j.get('class'),j.get('order'),j.get('family')
  if f in F: return F[f]
  if o in O: return O[o]
  if o=='Charadriiformes': return 'limi'
  if o=='Passeriformes': return 'cant'
  if o=='Carnivora': return 'carn'
  if o in('Artiodactyla','Cetartiodactyla'): return 'ungu'
  if o=='Sirenia': return 'cete'
  if o=='Squamata': return 'llan'
  return {'Aves':'avx','Mammalia':'eric','Reptilia':'llan','Amphibia':'gran'}.get(c,'alta')
