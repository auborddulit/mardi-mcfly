# Suivi

## Étapes
- [x] 1. Le calendrier complet : Agenda, Semaine, Mois, détail d'un événement,
  créer, modifier et supprimer, rappels, recherche, réglages, « À propos ».
  **Essayée sur le téléphone le 31/12/2026 (version 0.1.28) : « Ça marche ».**
- [ ] 2. Les à-côtés : widget, icône qui affiche le jour, fichiers `.ics`

### Les morceaux de l'étape 1
L'étape 1 reste une seule étape ; elle est livrée en plusieurs demandes de
fusion, chacune essayable sur le téléphone.

Découpage validé par l'utilisateur le 30/12/2026 :

- [x] Morceau 1 : le squelette de l'app, le premier lancement et la demande
  d'accès aux agendas, la barre d'onglets et la vue Agenda en lecture seule.
  **Fusionné le 30/12/2026 (demande n° 6).**
- [x] Morceau 2 : la vue Semaine, en lecture seule.
  **Fusionné le 30/12/2026 (demande n° 7).**
- [x] Morceau 3 : la vue Mois, et la réouverture sur la dernière vue utilisée.
  **Fusionné le 30/12/2026 (demande n° 8).**
- [x] Morceau 4 : le détail d'un événement, en lecture seule.
  **Fusionné le 30/12/2026 (demande n° 9).**
- [x] Morceau 5 : les réglages, « Agendas affichés » et « À propos ».
  **Fusionné le 30/12/2026 (demande n° 10).**
- [x] Morceau 6 : créer, modifier et supprimer un événement simple (la
  première écriture dans les agendas).
  **Fusionné le 30/12/2026 (demande n° 11).**
- [x] Morceau 7 : les répétitions (choisir, personnaliser, modifier et
  supprimer un événement répété).
  **Fusionné le 30/12/2026 (demande n° 12).**
- [x] Morceau 8 : les rappels.
  **Fusionné le 30/12/2026 (demande n° 14).**
- [x] Morceau 9 : chercher.
  **Fusionné le 31/12/2026 (demande n° 15).**
- [x] Morceau 10 : les finitions avant de désinstaller Etar (lecteur d'écran,
  texte agrandi, première vraie version).
  **Fusionné le 31/12/2026 (demande n° 16). Premières vraies versions : 0.1.25,
  puis 0.1.28 avec les finitions.**

L'utilisateur a essayé les dix morceaux ensemble, à la fin.

### Ce que fait le morceau 1
- Premier lancement (`10`), accès refusé (`11`), agenda vide (`12`), aucun
  agenda (`13`), lecture impossible (`22`).
- Vue Agenda (`01`, `19`, `20`) : lecture seule, elle se met à jour toute
  seule quand un agenda change.
- Barre d'onglets : Semaine et Mois affichent le bandeau « Pas encore
  disponible dans cette version d'essai. » (`21`), comme la loupe, la roue
  dentée, « + Ajouter » et l'appui sur un événement.
- L'app d'essai s'installe à côté de la vraie et d'Etar : elle s'appelle
  « Mardi McFly » avec la version « 0.1.N-dev ».

### Ce que fait le morceau 2
- Vue Semaine (`02`, `23`, `24`) : l'en-tête « Juin 2026 · sem. 25 », la
  pastille « Aujourd'hui », la carte des sept jours avec la mini-grille, puis
  la liste du jour choisi. Lecture seule.
- Un appui sur une date ou dans sa colonne choisit le jour. Un balayage sur la
  carte change de semaine. « Aujourd'hui » ramène à la date du jour.
- La loupe, « + Ajouter », « Ajouter un événement », l'appui sur un événement
  et l'appui long sur la mini-grille affichent encore le bandeau « Pas encore
  disponible ». L'onglet Mois aussi.

### Ce que fait le morceau 3
- Vue Mois (`03`, `25`) : l'en-tête « Juin 2026 », la pastille « Aujourd'hui »,
  la carte du mois en points de couleur avec la semaine du jour choisi
  dépliée, puis la liste du jour choisi. Lecture seule.
- Un appui sur un jour le choisit ; un second appui sur le jour déjà choisi
  ouvre la vue Semaine à ce jour. Un balayage sur la carte change de mois.
- L'app se rouvre sur la dernière vue utilisée (Agenda, Semaine ou Mois).
- La loupe, « + Ajouter », « Ajouter un événement » et l'appui sur un
  événement affichent encore le bandeau « Pas encore disponible ».

### Ce que fait le morceau 4
- Un appui sur un événement, dans Agenda, Semaine ou Mois, ouvre l'écran
  « Événement » (`06`, `26`, `27`) : le titre avec la barre de couleur de son
  agenda, la date et les heures, une pastille (« Aujourd'hui · dans 20 min »)
  et la durée, puis une carte avec le lieu, l'agenda, la répétition, les
  rappels, les invités et la note. Lecture seule.
- Une ligne sans contenu n'est pas affichée. Un événement fini a une pastille
  grise. Un invité sans nom est écrit par son adresse.
- Toucher le lieu l'ouvre dans l'app de cartes du téléphone ; toucher une
  adresse de site soulignée l'ouvre dans le navigateur. S'il n'y a aucune app
  pour ça, un bandeau le dit.
- Le crayon et le menu ⋮ (« Partager », « Dupliquer », « Supprimer », `28`)
  affichent encore le bandeau « Pas encore disponible ». Un agenda en lecture
  seule n'a ni crayon ni « Supprimer ».
- Un événement supprimé ou déplacé pendant qu'il est ouvert : « Cet événement
  n'existe plus », avec « Retour » (`29`).
- La flèche et le geste de retour ramènent à la vue d'où on vient, au même
  jour et au même endroit de la liste.

### Ce que fait le morceau 5
- La roue dentée de l'onglet Agenda ouvre les Réglages (`04`, `30`) :
  « Agendas affichés », « Couleurs des événements », « Premier jour de la
  semaine », Thème, Couleur d'accent, Langue, « À propos », puis la ligne de
  version. Chaque changement s'applique tout de suite.
- « Agendas affichés » (`09`, `18`) : les agendas rangés par compte, un
  interrupteur pour afficher ou cacher chacun ; en mode « De l'app », toucher
  un agenda déplie les six accents pour changer sa couleur.
- « Couleurs des événements » : « De l'app » ou « Des agendas » (`05`, `33`).
  Dans ce second mode, le nom de l'agenda s'écrit en gris.
- « À propos » (`14`, `32`) : version, « Quoi de neuf » (`31`), ce que l'appli
  envoie sur Internet (rien), licence, code source, auteur, bibliothèques
  dépliées sur place, crédit de la police.
- La loupe, « + Ajouter », le crayon et le menu ⋮ affichent encore le bandeau
  « Pas encore disponible ».

### Ce que fait le morceau 6
- « + Ajouter », « Ajouter un événement » d'un jour vide et l'appui long sur
  la mini-grille ouvrent « Nouvel événement » (`07`, `36`, `37`) : titre,
  « Toute la journée », début et fin, lieu, agenda, rappels, note, puis
  « Enregistrer ».
- Le crayon du détail ouvre le même écran déjà rempli (`35`).
- Les boîtes du formulaire : choisir une date (`38`), une heure (`39`),
  l'agenda (`40`), les rappels (`41`), un autre délai (`42`), et « Quitter
  sans enregistrer ? » (`43`).
- Le menu ⋮ du détail : « Partager » passe un texte à une autre app,
  « Dupliquer » ouvre un nouvel événement déjà rempli, « Supprimer » pose la
  question « Supprimer cet événement ? » (`44`).
- Après chaque écriture, l'app relit l'événement dans le téléphone avant de
  dire « Événement enregistré. » ou « Événement supprimé. ». Sinon elle dit
  que ça n'a pas marché, et le formulaire reste ouvert avec la saisie.
- Pas encore dans ce morceau : la répétition, modifier ou supprimer un
  événement répété (voir le morceau 7), la loupe.

### Ce que fait le morceau 7
- La ligne « Répétition » du formulaire ouvre une boîte (`45`) : « Jamais »,
  « Chaque jour », « Chaque semaine » (le jour de l'événement), « Chaque
  mois » (son numéro), « Chaque année » (sa date), et « Personnaliser… ».
- L'écran « Personnaliser » (`46`, `47`) : en jours, semaines, mois ou
  années ; tous les combien ; les jours de la semaine, ou « le 17 » ou « le
  3ᵉ mercredi » ; la fin (jamais, à une date, après un nombre de fois). Une
  phrase redit le tout : « Toutes les 2 semaines, le mercredi, jusqu'au
  30 juin ».
- Le crayon ouvre aussi un événement répété. Au moment d'enregistrer, l'app
  demande pour lesquels (`48`) : « Seulement celui-ci », « Celui-ci et les
  suivants » ou « Tous », avec la conséquence du choix coché.
- « Supprimer » d'un événement répété pose la même question à trois choix
  (`49`), « Seulement celui-ci » coché d'office.
- Une répétition créée ailleurs et trop particulière s'affiche
  « Particulière », sans flèche ; un appui dit pourquoi (`50`). Le reste de
  l'événement se modifie quand même.
- Pas encore : les rappels (morceau 8), la loupe (morceau 9).

### Ce que fait le morceau 8
- Un rappel affiche une notification (`15`, `51`, `52`) : le titre, les
  heures, le lieu, et le bouton « Vu ». Le téléphone décompte lui-même « dans
  10 min » en haut. La toucher ouvre l'événement.
- Les rappels sont rattrapés après un redémarrage du téléphone.
- La carte « Autorise les notifications pour recevoir tes rappels » (`16`,
  `53`, `54`) apparaît en haut des trois vues dès qu'un événement à venir a un
  rappel. Après un refus, elle ne revient plus.
- Les Réglages ont une section « Rappels » avec la ligne « Notifications » :
  « Autorisées » ou « Coupées » (`55`, `56`).
- Pas encore : la loupe (morceau 9).

### Ce que fait le morceau 9
- La loupe, dans Agenda, Semaine et Mois, ouvre « Chercher » (`08`, `57`) : le
  clavier s'ouvre, et la liste se remplit pendant qu'on écrit.
- Les résultats (`08`, `58`, `59`) : le nombre d'événements, puis « À venir »
  du plus proche au plus lointain, et « Passés » du plus récent au plus ancien.
  Sans résultat : « Aucun événement trouvé. » (`17`).
- Un appui ouvre l'événement ; le retour ramène à la même liste.
- Le bandeau « Pas encore disponible » (`21`) n'existe plus : tout ce qui
  était prévu à l'étape 1 est là, sauf les finitions (morceau 10).

### Ce que fait le morceau 10
- Le texte agrandi, jusqu'à 200 % (`61` à `63`) : avant, les heures étaient
  coupées (« 09:0 ») dans toutes les listes, ainsi que l'en-tête de Semaine et
  de Mois, le bouton du premier lancement et plusieurs choix du formulaire.
- À la taille normale, deux corrections (`60`) : l'année disparaissait en
  septembre dans la vue Semaine, et une longue adresse pouvait cacher le nom de
  l'agenda.
- Le bouton « + Ajouter » n'avait pas de nom pour le lecteur d'écran.
- L'app pèse 2,9 Mo au lieu de 25.

## Décisions prises (30/12/2026)
- Nom : Mardi McFly. Signature : « Nom de Zeus, on est quel jour ? »
- Une app neuve faite avec le kit, pas un fork d'Etar.
- Trois vues dans une barre d'onglets : Agenda · Semaine · Mois.
- Semaine : une mini-grille de blocs de couleur sans texte, et la liste du jour
  sélectionné dessous.
- Mois : des points de couleur, la semaine du jour sélectionné dépliée avec
  ses titres, et la liste du jour sélectionné dessous.
- Agenda : la date en colonne à gauche, le jour courant sur fond teinté.
- Les événements sont des lignes nues, sans cartes, dans les trois vues
  (écart au guide).
- Couleurs des événements : un réglage « De l'app · Des agendas ».
- Icône : calendrier de bureau à deux cases et chiffres à segments (piste
  « H3 »), conforme au style Arcticons. 32 dessins : « 88 » et les jours 01 à
  31. Le convertisseur du pack Trait d'Union les accepte tous.
- La roue dentée des réglages n'est que sur l'onglet Agenda.
- L'app se rouvre sur la dernière vue utilisée, sans réglage.
- Le mois avance page par page. Un appui long sur un jour de la mini-grille
  crée un événement.
- Les rappels sont gérés par Mardi McFly dès l'étape 1.
- Deux étapes seulement.
- Détail d'un événement et Nouvel événement : maquettes validées (`06`, `07`).
  Le détail garde le menu ⋮ et n'a pas de réponse aux invitations. Pas de
  saisie rapide en une phrase.
- Réglages : la couleur d'accent se choisit sur place, sans autre écran ;
  « Premier jour de la semaine » est un choix à deux cases.
- Chercher et « Agendas affichés » : maquettes validées (`08`, `09`).
- Premier lancement, permission refusée, agenda vide, aucun agenda : maquettes
  validées (`10` à `13`). Les deux dernières n'existent qu'en clair.
- « À propos », notification de rappel, demande des notifications, recherche
  sans résultat, « Agendas affichés » en couleurs des agendas : maquettes
  validées (`14` à `18`). Tous les écrans de l'étape 1 sont maquettés.
- Notification de rappel : un seul bouton, « Vu ». Pas de report du rappel.
- Rappel d'office sur un nouvel événement : 30 min avant. Délais proposés :
  à l'heure, 10 min, 30 min, 1 h, 1 jour avant, et « Autre ».
- Répétitions : jamais, chaque jour, semaine, mois, année, et
  « Personnaliser ».
- « Premier jour de la semaine » : Lundi ou Dimanche.
- Semaine : toujours sept jours, numéro de semaine toujours affiché.
- La barre d'onglets reste dans Mardi McFly, pas dans le kit.
- Le kit est corrigé (sa demande de fusion n° 16, fusionnée le 30/12/2026) :
  cases de choix et pastilles de couleur d'accent aux tailles de l'image du
  guide. La zone à toucher de 48 n'a pas encore été essayée au doigt.
- La demande des notifications est une carte en haut de l'accueil, pas une
  question au premier lancement.
- Cases de choix : la petite taille de l'image du guide fait foi (32 de haut),
  pas celle du kit programmé (44).

## Décisions prises pendant le morceau 1 (30/12/2026)
- Agenda : les jours sans événement sont sautés ; aujourd'hui est toujours
  affiché, même vide (« Aujourd'hui · rien de prévu », sans ligne de l'heure).
- Agenda : à l'ouverture, aujourd'hui est en haut ; les jours passés sont
  au-dessus, en remontant.
- Ce qui n'est pas encore branché reste visible et répond par un bandeau.
- Fabrication : les outils sont téléchargés d'abord sur la copie officielle
  de Maven Central hébergée par Google, puis sur Maven Central. Décidé après
  une panne « trop de demandes » chez GitHub. Rien de ça n'est dans l'app.
- Un agenda caché dans Etar est caché ici aussi : les deux apps lisent le même
  réglage du téléphone. Plus tard, l'interrupteur d'« Agendas affichés »
  écrira ce même réglage : à confirmer au moment de ce morceau.
- Un événement sur plusieurs jours apparaît sur chaque jour : « 22:00 début »,
  « 07:30 fin », ou « Journée » avec « Jour 2 sur 3 » (`19`).
- Si le téléphone ne répond pas : une carte « Les agendas du téléphone ne
  répondent pas » avec « Réessayer » (`22`).
- Un événement sans titre s'écrit « Sans titre », en gris.
- Maquettes ajoutées : `19` à `22`, en clair seulement.

## Décisions prises pendant le morceau 2 (30/12/2026)
- La mini-grille montre 8 h – 20 h et s'étire juste ce qu'il faut les semaines
  où un événement commence plus tôt ou finit plus tard. La carte garde sa
  taille. Un train de nuit de 22:00 à 07:30 donne 6 h – 24 h (`23`).
- Deux événements en même temps sont côte à côte dans la colonne du jour.
- Chaque événement « Journée » est un petit trait de couleur sous la date,
  trois au plus.
- Un jour sans événement : « Rien de prévu ce jour-là. », le prochain
  événement s'il y en a un dans l'année qui suit, et le bouton « Ajouter un
  événement ». Le bouton flottant « + Ajouter » reste aussi (`24`).
- Maquettes ajoutées : `23` et `24`, en clair seulement.

### Décidé par Claude Code pour le morceau 2
- Un bloc très court se dessine sur une demi-heure, pour rester visible.
- Un événement à heures qui dure plusieurs jours est un bloc dans chaque jour
  (toute la colonne pour un jour du milieu) ; seuls les événements « Journée »
  sont des traits sous la date.
- Le temps écrit après le nombre d'événements (« 3 h 30 ») est la somme des
  durées des événements à heures du jour.
- Le mois écrit en haut est celui du jour choisi. Après un balayage, le même
  jour de la semaine reste choisi.
- Un second appui sur l'onglet Semaine ramène à aujourd'hui, comme pour Agenda.
- Les événements d'un jour passé sont écrits en gris, comme dans l'Agenda.
- Sans accès aux agendas, l'onglet Semaine montre la même carte d'état que
  l'Agenda.
- La semaine commence le lundi en attendant le réglage « Premier jour de la
  semaine » (morceau 5). Le calcul sait déjà commencer le dimanche.
- L'app ne retient pas encore la dernière vue utilisée : c'est prévu au
  morceau 3.

## Décisions prises pendant le morceau 3 (30/12/2026)
- Mois : un point de couleur par événement, quatre au plus, dans l'ordre de la
  liste du jour. Trois réunions « Travail » et un dîner « Perso » donnent
  trois points bleus et un orange.
- Un mois de six semaines rend la carte plus haute et l'écran défile ; un jour
  sans événement affiche le même bloc que dans la vue Semaine (`25`).
- Après un balayage vers un autre mois, le même numéro de jour est choisi (du
  17 juin au 17 juillet) ; dans un mois plus court, son dernier jour (du
  31 mars au 30 avril).
- Maquette ajoutée : `25`, en clair seulement.

### Décidé par Claude Code pour le morceau 3
- Pendant un balayage, le mois voisin montre déjà dépliée la semaine du jour
  qui sera choisi en y arrivant.
- Toucher un jour gris du mois voisin le choisit et passe à son mois.
- Dans la semaine dépliée, un titre passe à la ligne entre deux mots ; un mot
  trop long pour la colonne est coupé au bord, comme sur la maquette `03`.
- Les points des jours gris du mois voisin sont plus pâles, comme sur la
  maquette `03`.
- La vue Mois n'écrit pas le temps occupé (« 3 h 30 ») après le nombre
  d'événements : la maquette `03` ne le montre pas.
- Un second appui sur l'onglet Mois ramène à aujourd'hui.
- Le jour choisi est le même dans Semaine et dans Mois. À chaque ouverture de
  l'app, c'est aujourd'hui : seule la vue est retenue, pas le jour.
- Pour le lecteur d'écran, le jour déjà choisi annonce « voir la semaine ».

## Décisions prises pendant le morceau 4 (30/12/2026)
- Maquettes ajoutées, en clair seulement : `26` (une Journée d'un agenda en
  lecture seule), `27` (plusieurs jours, déjà fini), `28` (le menu ⋮) et `29`
  (l'événement n'existe plus).
- Les nombres s'écrivent en chiffres : « Toutes les 2 semaines, le mercredi ».
  La maquette `06` écrit encore « deux » : c'est la seule différence de texte
  voulue avec elle.
- Les textes de la pastille, des rappels et des répétitions sont ceux de la
  planche validée : « Aujourd'hui · dans 20 min », « En cours · finit dans
  40 min », « Aujourd'hui · terminé », « Demain », « Dans 4 jours », « Dans
  3 semaines », « Il y a 2 mois » ; « À l'heure », « 10 min avant », « 1 jour
  avant » ; « Chaque mois, le 17, jusqu'au 30 juin 2027 », « Chaque mois, le
  2ᵉ mardi », « Chaque jour, 10 fois », et « Répétition particulière, créée
  dans une autre app » quand l'app ne sait pas la dire sans risque d'erreur.
- Le lieu et les adresses de sites s'ouvrent dans une autre app (cartes,
  navigateur). L'app elle-même ne va toujours pas sur Internet.

- Sous le nom de l'agenda, l'écran écrit le nom du compte tel qu'il est rangé
  dans le téléphone (souvent une adresse), puis « lecture seule » s'il y a
  lieu. Les maquettes écrivent « Agenda Nextcloud · camille » : le nom de
  l'app qui synchronise ne se lit qu'en regardant les autres apps installées,
  ce que l'app ne fait pas.

### Décidé par Claude Code pour le morceau 4
- La date n'écrit l'année que si ce n'est pas l'année en cours : « Jeudi
  17 juin 2027 · 10:00 – 11:30 ».
- Les délais : en jours jusqu'à 13 jours, puis en semaines entières jusqu'à
  deux mois, puis en mois, puis en années.
- Une adresse de site est reconnue si elle commence par « http » ou « www »,
  ou si un nom de site est suivi d'un chemin (« exemple.fr/sprint-12 »). Un
  nom de site seul (« exemple.fr ») reste du texte ordinaire, pour ne pas
  souligner une fin de phrase par erreur.
- La note est affichée telle quelle, sans mise en forme.
- Tous les invités rangés dans l'événement sont comptés, l'organisateur
  compris.
- Un rappel réglé ailleurs pour sonner après le début s'écrit « 10 min
  après ».
- Si l'événement ne peut pas être lu (accès retiré, panne), l'écran se
  referme et l'accueil affiche sa carte déjà validée (`11` ou `22`).
- Les rangs s'écrivent « 1ᵉʳ », « 2ᵉ ».

## Décisions prises pendant le morceau 5 (30/12/2026)
- Maquettes ajoutées : `30` (le bas des Réglages), `31` (« Quoi de neuf »),
  `32` (« À propos », bibliothèques dépliées), en clair seulement, et `33`
  (Semaine avec les couleurs des agendas, en sombre).
- « Licence » et « Code source » passent la main au navigateur du téléphone.
  L'app elle-même ne va toujours pas sur Internet.
- Mode « Des agendas » : une couleur qui se voit mal sur le fond est ajustée,
  comme le veut le cahier des charges. Le jaune des « Jours fériés » est donc
  plus foncé en thème clair que sur les maquettes `05` et `18`, dessinées
  avant ce choix.
- Éteindre un agenda dans « Agendas affichés » écrit la case « affiché » du
  téléphone, commune à toutes les apps de calendrier : il disparaît aussi
  d'Etar, et ses rappels ne sonnent plus. La phrase d'aide le dit ; elle est
  donc plus longue que sur les maquettes `09` et `18`.

### Décidé par Claude Code pour le morceau 5
- La couleur choisie pour un agenda (ses six accents) reste dans l'app : rien
  n'est écrit dans le téléphone pour ça.
- Si le téléphone refuse d'afficher ou de cacher un agenda, un bandeau dit
  « Ce changement n'a pas pu être enregistré. » et l'interrupteur reprend sa
  place.
- Sans accès aux agendas, sans agenda, ou si le téléphone ne répond pas,
  « Agendas affichés » montre la même carte que l'accueil (`11`, `13`, `22`),
  et « 4 sur 5 » n'est pas écrit dans les Réglages.
- Les agendas d'un compte sont rangés sous le nom de ce compte tel qu'il est
  dans le téléphone ; ceux qui n'ont pas de compte sous « Sur le téléphone ».
- Une semaine qui commence le dimanche porte le numéro de son lundi (du
  dimanche 14 au samedi 20 juin 2026 : semaine 25).
- La langue : à partir d'Android 13, c'est le téléphone qui la garde (le même
  choix se voit dans ses réglages, à la page de l'app). Sur Android 10 à 12,
  l'app la garde elle-même.
- « Quoi de neuf » lit `CHANGELOG.md`, copié dans l'app à chaque fabrication ;
  seul le numéro de version est écrit en titre.
- En mode « Des agendas », la pastille de l'agenda dans le détail d'un
  événement est grise.
- En anglais, le choix des couleurs s'écrit « App · Calendars ».
- Bibliothèques citées dans « À propos » : Jetpack Compose, Material 3,
  AndroidX Activity et Kotlin (Apache-2.0), le kit graphisme (MIT). Toutes
  compatibles avec la GPL-3.0.

## Décisions prises pendant le morceau 6 (30/12/2026)
- Maquettes ajoutées, en clair seulement : `35` à `44` (le formulaire déjà
  rempli, la Journée, la fin avant le début, les boîtes de date, d'heure,
  d'agenda, de rappels et d'autre délai, « Quitter sans enregistrer ? »,
  « Supprimer cet événement ? »).
- Un événement organisé par quelqu'un d'autre : l'app permet de le supprimer
  de son agenda, pas de le modifier. Il n'a donc pas de crayon.
- Agenda d'un nouvel événement : le dernier utilisé.
- Rappel d'une Journée : à heure fixe, d'office « Le jour même à 9:00 ». La
  liste propose aussi « La veille à 18:00 », « La veille à 9:00 »,
  « 1 semaine avant à 9:00 » et « Autre… ».
- « Partager » envoie un texte : le titre, la date et les heures, le lieu. Ni
  la note, ni les invités. Le fichier de calendrier viendra à l'étape 2.
- Boîte « Agenda » : la phrase d'aide est « Les agendas cachés ou en lecture
  seule ne sont pas proposés. », plus longue que sur la maquette `40`
  (validé après coup par l'utilisateur).

## Décisions prises pendant le morceau 7 (30/12/2026)
- Maquettes ajoutées, en clair seulement : `45` à `50` (la boîte
  « Répétition », « Personnaliser » en semaines et en mois, « Enregistrer
  pour… », « Supprimer cet événement ? » à trois choix, la répétition créée
  ailleurs).
- « Personnaliser » : le choix Jours · Semaines · Mois · Années prend toute
  la largeur, le nombre et son mot sont sur la ligne du dessous (la première
  version, où le choix était à côté du nombre, « prenait trop de place »).
- La question à trois choix est posée au moment d'enregistrer, pas à
  l'ouverture du formulaire.

### Décidé par Claude Code pour le morceau 7
- L'app écrit dans une série comme le font Android et Etar (leur code a été
  lu, rien n'en est copié) :
  - « Seulement celui-ci » : le téléphone met ce passage à part, rattaché à
    la série ; supprimé, il est marqué « annulé ».
  - « Celui-ci et les suivants » : la série est arrêtée juste avant ce
    passage, et un nouvel événement est créé pour la suite. Depuis le premier
    passage, c'est la même chose que « Tous ». Pour supprimer : la série est
    seulement arrêtée.
  - « Tous » : la série entière est modifiée ; si le passage affiché change
    de jour ou d'heure, toute la série bouge d'autant.
- Choix qui ne sont pas toujours proposés :
  - « Seulement celui-ci » n'est pas proposé si la répétition ou « Toute la
    journée » ont changé : ça n'aurait pas de sens pour un seul passage.
  - « Celui-ci et les suivants » n'est pas proposé à l'enregistrement si
    l'événement a des invités (l'app n'écrit jamais d'invités : la suite les
    perdrait), ni pour une série faite aussi de dates ajoutées à la main
    ailleurs, ni pour une série « 10 fois » dont le téléphone ne dit pas la
    fin.
- Une série « 10 fois » coupée en deux : la suite s'arrête le jour où la série
  s'arrêtait (le nombre de fois devient une date).
- Un passage déjà modifié à part se modifie et se supprime seul, sans la
  question à trois choix. Sa ligne « Répétition » montre celle de la série,
  sans flèche, et dit : « Cet événement a déjà été modifié à part. Sa
  répétition se change depuis un autre événement de la série. » Texte sans
  maquette, validé par l'utilisateur le 30/12/2026.
- Textes écrits sur le modèle de ceux des maquettes `48` et `49`, validés
  par l'utilisateur le 30/12/2026 : « L'événement du mercredi 17 juin et tous les suivants
  changent. Ceux d'avant restent comme avant. », « Tous les événements de la
  série changent, ceux d'avant aussi. », et les mêmes avec « seront effacés
  de l'agenda … » pour la suppression.
- Dans « Personnaliser », le jour de l'événement reste toujours coché ; un
  appui dessus le dit par un bandeau (« Le mercredi reste coché : c'est le
  jour de l'événement. »). Les jours commencent le lundi ou le dimanche,
  comme dans les réglages.
- « À une date » propose une fin : une semaine plus tard pour « en jours »,
  un mois pour « en semaines », un an pour « en mois », cinq ans pour « en
  années ». « Après… » propose 10 fois. Le nombre va de 1 à 99, les fois de
  1 à 999.
- Changer la date du début fait suivre la répétition : « chaque semaine, le
  vendredi » devient « le samedi ». Si le début passe après la fin de la
  répétition, « Enregistrer » le dit par un bandeau et n'écrit rien.
- Une répétition faite dans « Personnaliser » : dans la boîte « Répétition »,
  la coche est sur la ligne « Personnaliser… » (état sans maquette, image
  `45-repetition-personnalisee` dessinée par les tests).
- Dans le formulaire et « Personnaliser », une fin dans l'année en cours
  s'écrit sans l'année (« jusqu'au 30 juin », comme la maquette `46`) ; le
  détail garde l'année.
- Une répétition simple mais que « Personnaliser » ne sait pas montrer (par
  exemple « chaque mois, le 1ᵉʳ et le 15 ») s'affiche en toutes lettres, sans
  flèche, comme une répétition particulière.
- Une série sans règle, faite seulement de dates ajoutées dans une autre app
  (très rare) : pas de crayon, et la suppression ne propose que « Tous ».
- Un événement répété enregistré sans aucun changement : pas de question,
  rien n'est écrit.

## Décisions prises pendant le morceau 8 (30/12/2026)
- Maquettes ajoutées, en clair seulement : `51` à `56`.
- « dans 10 min » est décompté par le téléphone, en petit en haut de la
  notification. L'autre choix était un texte fixe, qui devenait vite faux.
- Une notification pas encore vue reste là, même une fois l'événement fini.
- Au départ, un rappel sonne et s'affiche en bandeau en haut de l'écran.
- Un événement d'un autre jour écrit sa date, et une « Journée » écrit
  « Mercredi 17 juin · Journée » (`52`).
- La carte des notifications apparaît dès qu'un événement à venir a un
  rappel, sur les trois vues. Après un refus, elle disparaît ; la ligne
  « Notifications » des Réglages permet de changer d'avis.

### Décidé par Claude Code pour le morceau 8
- L'app écoute l'annonce de rappel du calendrier du téléphone, et garde sa
  propre liste de ce qui est attendu, déjà sonné et pas encore vu : des
  numéros et des heures, aucun titre, hors des sauvegardes.
- Un rappel manqué parce que le téléphone était éteint sonne au redémarrage,
  même si l'événement est fini, jusqu'à 8 jours après.
- Un rappel découvert en retard ne sonne que s'il a moins de deux heures et si
  l'événement n'est pas fini. Créer à 9:45 un événement pour 10:00 avec
  « 30 min avant » fait donc sonner tout de suite.
- Une seule notification par événement : son rappel suivant remplace le
  premier. Les notifications pas encore vues reviennent sans bruit après un
  redémarrage.
- Un titre changé se corrige sans bruit ; un événement supprimé ou déplacé
  retire sa notification.
- Ne sonnent pas : un événement annulé ou refusé, un agenda caché, un rappel
  réglé pour partir par mail ou par SMS.
- Pour une « Journée », le haut de la notification dit depuis quand le rappel
  est là.
- Si un formulaire est en cours quand on touche une notification, il reste
  devant avec sa saisie ; l'événement apparaît quand il se ferme.
- Si le téléphone ne pose plus sa question, le bouton ouvre ses réglages.
- Une alarme de secours vérifie une minute après l'heure prévue, au cas où le
  téléphone oublierait son annonce. Elle peut avoir quelques minutes de retard
  quand le téléphone dort.
- Deux autorisations de plus : afficher des notifications, et être prévenue du
  redémarrage. Rien n'est écrit dans les agendas pour les rappels, donc l'app
  ne sait pas si Etar a déjà sonné, et Etar ne le sait pas non plus.

## Décisions prises pendant le morceau 9 (31/12/2026)
- Maquettes ajoutées, en clair seulement : `57` à `59`.
- Un événement répété n'apparaît qu'une fois, à sa prochaine date, avec « se
  répète ». L'autre choix, chaque date sur deux ans, remplissait la liste.
- Un agenda caché n'est pas fouillé.
- À l'ouverture : le clavier, « Titre ou lieu » dans le champ, et « Que
  cherches-tu ? » au milieu.
- L'année s'écrit seulement si ce n'est pas celle en cours. Un événement de
  plusieurs jours apparaît une fois, avec « Jour 1 sur 3 ».

### Décidé par Claude Code pour le morceau 9
- Ni les majuscules ni les accents ne comptent. Un bout de mot suffit, et
  plusieurs mots peuvent être dans n'importe quel ordre, à cheval sur le titre
  et le lieu (« train lyon »).
- Aucune limite de date, dans le passé comme dans le futur.
- Un événement en cours est rangé dans « À venir ».
- Une date d'une série modifiée à part est montrée seule si elle est la seule
  à correspondre (un « Point d'équipe » déplacé à Lyon, en cherchant « lyon »).
- Faire défiler la liste, ou la touche « chercher » du clavier, range le
  clavier.
- Fermer la recherche oublie ce qui était écrit. Rien n'en est gardé.
- Dupliquer un événement trouvé ferme la recherche et montre le jour du nouvel
  événement.
- Accès refusé ou téléphone qui ne répond pas : les mêmes cartes que sur
  l'accueil (`11`, `22`).

## Décisions prises pendant le morceau 10 (31/12/2026)
- Images ajoutées : `60` à `63`. Ce sont les vrais écrans, dessinés par les
  tests.
- Texte agrandi : les titres passent à la ligne et l'en-tête prend deux lignes.
- Mois, texte très agrandi : des points dans la semaine du jour choisi, pas des
  bouts de titres.
- « Sept. 2026 » quand le mois ne tient pas dans l'en-tête.
- La version reste 0.1. Après son essai, l'utilisateur a préféré y rester : ne
  pas passer en 1.0 sans qu'il le demande.

### Décidé par Claude Code pour le morceau 10
- Avec un texte agrandi, les noms des jours deviennent « L M M J V S D » et les
  heures de la grille « 8, 10, 12 » quand ils ne tiennent plus.
- Le cadran de l'heure ne grandit pas au-delà de 115 % : ses chiffres se
  chevaucheraient.
- Les choix de « Personnaliser » passent sur plusieurs lignes s'ils ne tiennent
  pas sur une seule.
- L'APK est allégé : l'outil d'Android retire le code qui ne sert pas. L'APK
  d'essai est allégé de la même façon, pour essayer la même app que la vraie.
- La fabrication refuse de publier une app signée avec une autre clé que celle
  du 31/12/2026 (seule son empreinte, publique, est dans le dépôt).
- Deux défauts viennent du kit et sont contournés ici : le bouton flottant sans
  nom pour le lecteur d'écran, et le bouton principal qui ne grandit pas avec
  le texte. À corriger dans le kit.

## L'icône agrandie (31/12/2026)
- L'utilisateur trouvait l'icône au trait trop petite sur l'écran d'accueil,
  en haut de l'app et dans les notifications. Taille choisie : « B, la plus
  grande » (`64-icone-au-trait-tailles`).
- Les 32 dessins de `branding/arcticons/` occupent maintenant 43 × 39 au lieu de
  35 × 32, avec le même trait de 1.
- Trait d'Union les reprend quand il est refabriqué : à la fusion de sa propre
  demande (préparée le même jour, à fusionner après celle-ci), sinon le lundi.
- L'icône du premier lancement et d'« À propos » grandit aussi : c'est le même
  dessin. Les maquettes plus anciennes montrent encore l'ancienne taille.
- L'icône en couleur de l'app garde sa taille : plus grande, un téléphone
  pourrait en rogner les coins.
- Le même jour, l'icône en couleur passe au style commun des apps : trait encre
  sur fond turquoise `#1FD6B5` (guide du kit, § 2). Les 32 dessins au trait ne
  changent pas : ils gardent la taille choisie ci-dessus.

### Décidé par Claude Code pour le morceau 6
- Un nouvel événement dure 1 heure. Il commence à l'heure touchée sur la
  mini-grille ; sinon à la prochaine demi-heure si c'est aujourd'hui, et à
  9:00 un autre jour. Depuis l'onglet Agenda, « + Ajouter » propose
  aujourd'hui ; depuis Semaine et Mois, le jour sélectionné.
- Changer le début déplace la fin d'autant : la durée reste la même.
- Seuls les agendas affichés et où l'on peut écrire sont proposés : un
  événement créé dans un agenda caché disparaîtrait aussitôt.
- S'il n'y a aucun agenda où écrire, un bandeau le dit et le formulaire ne
  s'ouvre pas.
- Un événement ne change pas d'agenda quand on le modifie : la ligne n'a pas
  de flèche, et un appui dit de le dupliquer pour le mettre ailleurs.
- Quand on modifie, l'app n'écrit que ce qui a changé, et garde le fuseau
  horaire d'origine de l'événement. Les invités ne sont pas touchés.
- « Dupliquer » ne copie ni les invités ni la répétition. La copie va dans le
  même agenda s'il accepte les écritures, sinon dans celui d'office.
- « Autre… » pour une Journée compte en jours ou en semaines, à 9:00. Un
  délai va de 0 à 999.
- Un événement sans titre s'enregistre : il s'affiche « Sans titre ».
- Un événement répété (ou un passage modifié d'une série) : le crayon et
  « Supprimer » répondaient « Pas encore disponible » jusqu'au morceau 7, qui
  les a branchés.
- La question avant de supprimer dit où l'événement sera effacé : « sur ce
  téléphone et partout où cet agenda est synchronisé », ou rien de plus pour
  un agenda qui ne vit que sur le téléphone.
- Après une création, l'app montre le jour du nouvel événement ; après une
  modification, elle rouvre l'événement.
- Le cadran de l'heure est celui d'Android : en 24 heures, ses chiffres ne
  sont pas rangés tout à fait comme sur la maquette `39`.
- Les boîtes du formulaire font toute la largeur de l'écran moins 20 dp de
  chaque côté ; dans celle de la date, chaque jour fait 48 dp à toucher.

### Décidé par Claude Code, sans effet sur ce que l'utilisateur choisit
- Les outils de fabrication sont ceux de l'essai « outils récents » du kit.
  Le kit est épinglé sur sa version du 30/12/2026 (après sa demande de fusion
  n° 16) : il n'a pas encore de numéro de version.
- L'app d'essai est signée avec une clé d'essai publique, rangée dans
  `keystore/essai.keystore` : elle ne protège rien et ne sert jamais à la
  vraie app, signée par les secrets du dépôt.
- Dans l'app, l'icône du haut affiche le jour du mois, comme sur les
  maquettes. L'icône du téléphone reste « 88 » jusqu'à l'étape 2.
- Sans événement à venir, l'Agenda affiche « Rien de prévu. » : les événements
  passés ne sont alors visibles qu'avec Semaine, Mois ou Chercher, quand ils
  existeront.
- Un second appui sur l'onglet Agenda ramène à aujourd'hui.
- Les heures s'écrivent sur 12 ou 24 heures, comme dans le téléphone.
- Les tests dessinent aussi les vrais écrans en image (`app/build/captures/`)
  pour les comparer aux maquettes ; les outils qui font ça ne sont pas dans
  l'app.
- L'APK pesait environ 25 Mo ; il est allégé depuis le morceau 10 (2,9 Mo).

## Questions en attente
- « À propos » écrit « Ce que l'appli envoie sur Internet » (le texte du kit
  et de la maquette `14`), puis « L'app n'a pas accès à Internet. » Le cahier
  des charges écrit « l'app » partout ailleurs : garder ainsi, ou demander au
  kit de changer son texte ?
- Le guide du kit demande un ticket par changement ; aucun n'a été ouvert pour
  le morceau 1.
- Étape 2 : quel widget (la liste des prochains événements, le mois, les
  deux) ?
- Étape 2 : l'icône qui affiche le jour demande un changement dans Paillasson.
  Trait d'Union contient déjà les 31 dessins et la ligne qu'il faut.
- Ce que l'app ne reprend pas d'Etar (liste dans `CLAUDE.md`) : à confirmer.

## Ce qui a été vérifié (morceau 1)
- L'app se fabrique, et 50 tests passent : 41 sur les calculs (jours de
  l'Agenda, événements sur plusieurs jours, durées, couleurs, chiffres de
  l'icône comparés aux 32 dessins) et 9 qui dessinent les écrans.
- L'APK ne demande que la lecture et l'écriture des agendas : pas de
  permission Internet.
- Les écrans dessinés par les tests ont été comparés aux maquettes `01`, `10`,
  `11`, `12`, `13`, `19`, `20` et `22` : mêmes textes, mêmes places à quelques
  points près. La carte d'état vient du kit : son texte est un peu plus petit
  que sur les maquettes.

## Ce qui a été vérifié (morceau 2)
- 101 tests passent, dont 47 sur les calculs de la semaine (numéro de semaine,
  placement des blocs, heures de la grille, événements sur plusieurs jours,
  prochain événement) et 4 nouveaux qui dessinent les écrans.
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `02` (clair
  et sombre), `23` et `24`.
- Pas vérifié : le balayage entre les semaines, l'appui sur un jour et l'appui
  long, qui demandent un téléphone.

## Ce qui a été vérifié (morceau 3)
- 125 tests passent, dont 20 sur les calculs du mois (semaines d'un mois de
  quatre, cinq ou six semaines, points de couleur, titres et « +1 », jour
  choisi après un balayage) et 4 nouveaux qui dessinent les écrans.
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `03` (clair
  et sombre) et `25`.
- Pas vérifié : le balayage entre les mois, l'appui et le second appui sur un
  jour, et la réouverture sur la dernière vue, qui demandent un téléphone.

## Ce qui a été vérifié (morceau 4)
- 217 tests passent, dont 58 sur les calculs du détail (lecture d'une
  répétition, délai avant ou après l'événement, durée, adresses de sites dans
  un texte), 20 qui vérifient mot pour mot les phrases en français et en
  anglais, 9 qui touchent le vrai écran (le menu, la lecture seule, le lieu,
  un lien, le retour, l'événement disparu) et 5 nouveaux qui le dessinent.
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `06` (clair
  et sombre), `26`, `27`, `28` et `29`.
- Pas vérifié : la lecture d'un vrai événement dans le téléphone (rappels,
  invités, répétition), l'ouverture de l'app de cartes et du navigateur, le
  geste de retour, et la mise à jour de l'écran quand l'événement change
  pendant qu'il est ouvert, qui demandent un téléphone.

## Ce qui a été vérifié (morceau 5)
- 254 tests passent, dont 6 sur les couleurs ajustées, 4 sur la lecture du
  journal des changements (dont le vrai `CHANGELOG.md`, dans les deux
  langues), 1 sur le numéro d'une semaine qui commence le dimanche, 6 sur ce
  que l'app garde de ses réglages et le rangement des agendas par compte,
  19 qui touchent puis dessinent les vrais écrans (chaque réglage, les
  interrupteurs, les accents dépliés, les bibliothèques, les liens, le
  bandeau d'échec), et 1 qui dessine la Semaine avec les couleurs des
  agendas, en clair et en sombre.
- Un de ces tests a trouvé un défaut, corrigé dans l'écran : le bandeau
  « Ce changement n'a pas pu être enregistré. » s'effaçait aussitôt.
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `04`, `09`
  (clair et sombre), `14` (clair et sombre), `18`, `05`, `30`, `31`, `32` et
  `33`. Le titre de la première section est un peu plus bas que sur les
  maquettes : c'est l'espacement du kit.
- Pas vérifié : l'écriture de « agenda affiché » dans un vrai téléphone et
  son effet dans Etar, le changement de langue, de thème et de couleur
  d'accent sur le téléphone (dont la couleur « Système » du fond d'écran),
  l'ouverture du navigateur, qui demandent un téléphone.

## Ce qui a été vérifié (morceau 6)
- 370 tests passent. Les nouveaux : 35 sur les calculs du formulaire (heure
  d'office, fin qui suit le début, rappels, ce qui est écrit pour une Journée,
  qui peut modifier quoi, les cases d'un mois), 2 sur l'heure touchée dans la
  mini-grille, 18 sur l'écriture contre un faux calendrier de téléphone
  (créer, modifier seulement ce qui a changé, supprimer, et chaque cas où le
  téléphone refuse, oublie ou garde l'événement), 12 sur le formulaire de
  l'ouverture à l'annonce, 9 sur ses textes dans les deux langues, 24 qui
  touchent puis dessinent le formulaire et ses boîtes, 9 de plus sur le
  détail (crayon, partage, copie, question avant de supprimer) et 7 sur les
  boutons d'ajout de l'accueil.
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `07` et
  `35` à `44`.
- Pas vérifié : toute écriture dans un vrai téléphone (créer, modifier,
  supprimer), et donc ce que DAVx⁵ en fait ensuite ; le clavier par-dessus le
  formulaire ; la feuille de partage ; l'appui long avec un vrai doigt.

## Ce qui a été vérifié (morceau 7)
- 481 tests passent. Les 111 nouveaux : 22 sur les calculs des répétitions
  (la règle écrite puis relue, « jusqu'au » qui compte le jour entier, couper
  une série, la décaler même à cheval sur le changement d'heure, l'écran
  « Personnaliser », quels choix sont proposés), 6 sur la répétition dans le
  formulaire, 23 sur l'écriture dans une série contre un faux calendrier de
  téléphone (les trois choix pour modifier et pour supprimer, et chaque cas
  où le téléphone refuse, oublie ou perd les rappels), 26 sur le formulaire
  de l'ouverture à l'annonce, 6 sur les phrases dans les deux langues, 24 qui
  touchent puis dessinent la boîte « Répétition », « Personnaliser » et
  « Enregistrer pour… », et 4 de plus sur le détail (la question à trois
  choix).
- Quatre anciens tests disaient « Pas encore disponible » pour la répétition
  et les événements répétés : ils vérifient maintenant le nouveau
  comportement (la boîte s'ouvre, le crayon ouvre le formulaire, la question
  à trois choix est posée).
- L'APK ne demande toujours que la lecture et l'écriture des agendas.
- Les écrans dessinés par les tests ont été comparés aux maquettes `45` à
  `50`.
- Pas vérifié : toute écriture dans une vraie série sur un téléphone, et ce
  que DAVx⁵ et le Nextcloud en font ensuite (surtout « Celui-ci et les
  suivants » et un passage supprimé seul) ; les séries « Toute la journée » ;
  le clavier par-dessus « Personnaliser ».

## Ce qui a été vérifié (morceau 8)
- 541 tests passent. Les 60 nouveaux : 22 sur le choix des rappels à faire
  sonner (téléphone éteint, événement ajouté en retard, changement d'heure,
  « Journée », jamais deux fois), 6 sur le texte de la notification dans les
  deux langues, 23 sur les notifications contre un faux calendrier de
  téléphone (« Vu », redémarrage, événement modifié ou supprimé, calendrier
  qui ne répond pas), 4 qui ouvrent l'app entière (depuis une notification,
  avant et après la réponse), et 5 sur la carte et la ligne des Réglages.
- L'APK demande maintenant quatre autorisations : lire et écrire les agendas,
  afficher des notifications, être prévenu du redémarrage. Toujours pas
  d'accès à Internet.
- Les écrans dessinés par les tests ont été comparés aux maquettes `53` à
  `56`.
- Pas vérifié, car il faut un téléphone : l'annonce réelle d'un rappel à
  l'heure, le son et le bandeau, le redémarrage, la question « Autoriser les
  notifications », l'aspect de la notification (`51`, `52`) et de sa petite
  icône.

## Ce qui a été vérifié (morceau 9)
- 578 tests passent. Les 37 nouveaux : 13 sur les calculs (accents, plusieurs
  mots, rangement, événements répétés ou sur plusieurs jours), 12 sur la
  lecture d'un faux calendrier de téléphone (agendas cachés, séries lointaines
  ou finies, téléphone qui ne répond pas, rien n'est écrit), 8 qui touchent
  l'écran, 1 qui dessine les images, 1 qui parcourt l'app entière (loupe,
  résultat, retour), et 2 de plus sur la loupe des trois vues.
- Un ancien test disait que la loupe répond « Pas encore disponible » : il
  vérifie maintenant qu'elle ouvre la recherche.
- L'APK demande les mêmes quatre autorisations qu'au morceau 8. Toujours pas
  d'accès à Internet.
- Les écrans dessinés par les tests ont été comparés aux maquettes `08` (clair
  et sombre), `17`, `57`, `58` et `59`.
- Pas vérifié, car il faut un téléphone : le clavier (ouverture, place
  laissée à la liste), et la vitesse avec beaucoup d'événements répétés
  anciens, que le téléphone doit calculer.

## Ce qui a été vérifié (morceau 10)
- 721 tests passent. Les écrans sont redessinés avec le texte à 200 %, et ceux
  des vues aussi sur un petit écran (360 dp).
- Chaque image est contrôlée : tout ce qui se touche a un nom pour le lecteur
  d'écran et fait au moins 48 dp ; à 200 %, aucun texte n'est coupé. Ce contrôle
  échoue 27 fois sur l'app du morceau 9, et plus du tout maintenant.
- À la taille normale, les écrans sont les mêmes qu'avant.
- Pas vérifié, car il faut un téléphone : le vrai lecteur d'écran (TalkBack), et
  l'app allégée, que les tests ne lancent pas.

## Ce qui n'a pas été vérifié
- L'utilisateur a essayé l'app le 31/12/2026 et dit « Ça marche », sans donner
  le détail de ce qu'il a testé.
- Le texte agrandi et les noms lus par le lecteur d'écran sont contrôlés par les
  tests depuis le morceau 10 ; on ne sait pas s'ils ont été essayés sur le
  téléphone.
- Les maquettes ont été contrôlées à l'œil, pas avec un lecteur d'écran.
- Personne n'a vérifié que le nom « Mardi McFly » est libre sur les magasins
  d'applications.

## Palette Conflent (31/12/2026)
- L'utilisateur a choisi une nouvelle palette pour toutes ses apps : Grenat,
  Abricot, Genêt, Sapin, Torrent, Gentiane (kit, demande n° 17).
- Un accent choisi à la main, pour l'app ou pour un agenda, devient celui qui
  le remplace : Sarcelle → Torrent, Bleu → Gentiane, Prune → Grenat, Cuivre →
  Abricot, Ocre → Genêt, Vert → Sapin.
- Un agenda jamais rangé à la main va dans l'accent le plus proche parmi les
  nouveaux : un bleu Nextcloud dans Torrent, un rouge dans Grenat, un violet
  dans Gentiane. Un vert clair reste dans Sapin, un gris va dans Torrent.
- L'icône de l'app garde sa couleur sarcelle.
- Les images de `maquettes/` montrent encore l'ancienne palette : elles font
  toujours foi pour les tailles et les textes, plus pour les accents.
