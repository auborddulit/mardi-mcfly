# Suivi

## Étapes
- [ ] 1. Le calendrier complet : Agenda, Semaine, Mois, détail d'un événement,
  créer, modifier et supprimer, rappels, recherche, réglages, « À propos »
- [ ] 2. Les à-côtés : widget, icône qui affiche le jour, fichiers `.ics`

### Les morceaux de l'étape 1
L'étape 1 reste une seule étape ; elle est livrée en plusieurs demandes de
fusion, chacune essayable sur le téléphone.

Découpage validé par l'utilisateur le 30/12/2026 :

- [ ] Morceau 1 : le squelette de l'app, le premier lancement et la demande
  d'accès aux agendas, la barre d'onglets et la vue Agenda en lecture seule.
  **Écrit (demande de fusion n° 6), à essayer sur le téléphone.**
- [ ] Morceau 2 : la vue Semaine, en lecture seule.
  **Écrit, à essayer sur le téléphone.**
- [ ] Morceau 3 : la vue Mois, et la réouverture sur la dernière vue utilisée.
- [ ] Morceau 4 : le détail d'un événement, en lecture seule.
- [ ] Morceau 5 : les réglages, « Agendas affichés » et « À propos ».
- [ ] Morceau 6 : créer, modifier et supprimer un événement simple (la
  première écriture dans les agendas).
- [ ] Morceau 7 : les répétitions, avec la maquette de « Personnaliser » à
  valider avant.
- [ ] Morceau 8 : les rappels.
- [ ] Morceau 9 : chercher.
- [ ] Morceau 10 : les finitions avant de désinstaller Etar (lecteur d'écran,
  texte agrandi, première vraie version).

L'utilisateur a demandé de continuer sans attendre son essai du morceau 1 : il
testera plus tard. Les morceaux 1 et 2 restent donc « à essayer ».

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
- L'APK pèse environ 25 Mo : il n'est pas allégé, comme celui de Trait
  d'Union. À revoir en fin d'étape 1.

## Questions en attente
- Les morceaux 1 et 2 n'ont pas encore été essayés sur le téléphone.
- L'écran « Personnaliser » d'une répétition n'a pas de maquette : à dessiner
  et à valider avant de le coder.
- « À propos » : le guide du kit écrit « Ce que l'appli envoie sur Internet »,
  le cahier des charges écrit « l'app » partout ailleurs. À trancher au
  morceau « À propos ».
- Le guide du kit demande un ticket par changement ; aucun n'a été ouvert pour
  le morceau 1.
- Le mode « Des agendas » en thème sombre n'est pas maquetté.
- Rappels : tant qu'Etar reste installé, chaque rappel peut s'afficher deux
  fois. Dire à l'utilisateur comment couper ceux d'Etar, ou attendre la fin de
  l'étape 1 pour le désinstaller ?
- Étape 2 : quel widget (la liste des prochains événements, le mois, les
  deux) ?
- Étape 2 : l'icône qui affiche le jour demande un changement dans Paillasson
  et dans Trait d'Union, qui ne savent pas encore le faire.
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

## Ce qui n'a pas été vérifié
- Rien n'a encore été essayé sur un téléphone : la lecture des vrais agendas,
  la question d'accès, la mise à jour quand un agenda change, le défilement
  vers le passé et le futur, les marges autour de l'encoche et de la barre de
  gestes.
- Rien n'a été essayé avec un lecteur d'écran ni avec un texte agrandi.
- Les maquettes ont été contrôlées à l'œil, pas avec un lecteur d'écran.
- Personne n'a vérifié que le nom « Mardi McFly » est libre sur les magasins
  d'applications.
