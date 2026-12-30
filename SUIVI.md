# Suivi

## Étapes
- [ ] 1. Le calendrier complet : Agenda, Semaine, Mois, détail d'un événement,
  créer, modifier et supprimer, rappels, recherche, réglages, « À propos »
- [ ] 2. Les à-côtés : widget, icône qui affiche le jour, fichiers `.ics`

Aucun code n'est encore écrit. Le dépôt contient le cahier des charges
(`CLAUDE.md`), les icônes (`branding/arcticons/`) et les maquettes validées
(`maquettes/`).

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

## Questions en attente
- Le mode « Des agendas » en thème sombre n'est pas maquetté.
- Rappels : tant qu'Etar reste installé, chaque rappel peut s'afficher deux
  fois. Dire à l'utilisateur comment couper ceux d'Etar, ou attendre la fin de
  l'étape 1 pour le désinstaller ?
- Étape 2 : quel widget (la liste des prochains événements, le mois, les
  deux) ?
- Étape 2 : l'icône qui affiche le jour demande un changement dans Paillasson
  et dans Trait d'Union, qui ne savent pas encore le faire.
- Ce que l'app ne reprend pas d'Etar (liste dans `CLAUDE.md`) : à confirmer.

## Ce qui n'a pas été vérifié
- Rien n'a été compilé ni essayé sur un téléphone.
- Les maquettes ont été contrôlées à l'œil, pas avec un lecteur d'écran.
- Personne n'a vérifié que le nom « Mardi McFly » est libre sur les magasins
  d'applications.
