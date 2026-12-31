# Mardi McFly — consignes pour Claude Code

*FR : Nom de Zeus, on est quel jour ? · EN : Great Scott, what day is it?*

- Dépôt : `mardi-mcfly`, public
- Identifiant : `io.github.auborddulit.mardimcfly`
- Nom affiché : « Mardi » fin, « McFly » en gras (`EnTeteAccueil`)
- Licence : GPL-3.0 ou ultérieure. Vérifier que chaque bibliothèque est
  compatible.

## Le kit fait foi
Le look et la façon de travailler viennent de `auborddulit/kit-graphisme-app`.
Avant de commencer, lire son `CLAUDE.md`, `GUIDE-DE-STYLE.md` et
`BRANCHER-LE-KIT.md`. En cas de contradiction, ce cahier des charges passe
avant le guide ; signaler toute contradiction au lieu de trancher seul.

- Une maquette validée avant tout changement d'écran.
- Tutoiement ; anglais dans `values/`, français dans `values-fr/`.
- Un bandeau, jamais de toast.
- Aucun service Google : l'app doit marcher sur CalyxOS.
- Icône : un petit calendrier de bureau, une barre de reliure au-dessus de
  deux cases, avec deux chiffres à segments penchés. C'est un dessin
  générique : ne pas reprendre le logo, les personnages, la voiture, les
  accessoires ni les images des films *Retour vers le futur*.

## Écarts au guide, validés le 30/12/2026
1. **Listes d'événements sans cartes.** Dans Agenda et dans la liste du jour
   de Semaine et de Mois, un événement est une ligne nue : les heures, une
   barre de couleur, le titre, puis le lieu ou la durée et le nom de l'agenda.
   Seules la mini-grille de la semaine et la grille du mois sont dans une
   carte grise.
2. **Couleurs des événements au choix.** Un réglage « Couleurs des
   événements » propose « De l'app » (chaque agenda est rangé dans l'un des
   six accents du kit) ou « Des agendas » (la couleur choisie dans chaque
   agenda). Le second mode est la seule exception à « aucun code couleur dans
   les écrans » : ces couleurs viennent des données de l'utilisateur.
3. **Icône à chiffres.** Les deux chiffres sont dessinés trait par trait, pas
   écrits avec une police. Il existe 32 dessins dans `branding/arcticons/` :
   `mardi_mcfly.svg` (« 88 », l'icône fixe) et `mardi_mcfly_01.svg` à
   `mardi_mcfly_31.svg` (un par jour du mois).

## Etar, l'app que celle-ci remplace
Mardi McFly remplace Etar (`Etar-Group/Etar-Calendar`, GPL-3.0) sur le
téléphone de l'utilisateur. C'est une app neuve, pas un fork : elle ne reprend
que l'utile. On peut lire le code d'Etar pour comprendre un comportement (les
rappels, les répétitions). Si du code en est copié, garder ses mentions de
copyright et le citer dans « À propos ».

## Façon de travailler
L'utilisateur n'est pas développeur. Claude Code écrit tout le code ;
l'utilisateur décide et teste sur son téléphone (Pixel sous CalyxOS).

**S'arrêter et demander** avant tout choix qui change ce que l'utilisateur
voit, ce que l'app écrit dans ses agendas, ou qui serait pénible à défaire.
Alors :
- poser la question avec l'outil de questions à choix cliquables ; sans cet
  outil, donner des choix numérotés ;
- une décision par question, 2 à 4 choix, celui conseillé en premier, marqué
  « (recommandé) » ;
- dire pour chaque choix ce que ça change au quotidien, avec un exemple. Aucun
  nom de bibliothèque, aucun sigle inexpliqué, aucun code ;
- attendre la réponse. Sans réponse, ne pas choisir à sa place.

**Décider seul** pour le reste (bibliothèques, organisation du code, tests) et
le dire en une phrase dans le compte rendu.

**À la fin de chaque étape**, s'arrêter et donner : ce qui marche, ce qui n'a
pas pu être vérifié, comment installer l'APK et quoi tester, geste par geste.
Puis demander par clic : « Ça marche », « Ça ne marche pas » ou « Je veux
changer quelque chose ». Ne commencer l'étape suivante qu'après « Ça marche ».

**En cas d'échec**, le dire simplement et proposer des solutions par clic. Ne
jamais affaiblir un test pour le faire passer.

Une branche et une demande de fusion par changement. Tenir à jour `SUIVI.md` :
étapes faites, décisions prises, questions en attente. Le lire en premier à
chaque nouvelle session.

## But
Un calendrier pour un seul utilisateur, qui affiche et modifie les agendas
déjà présents sur le téléphone. Il ne synchronise rien lui-même : c'est le
travail d'une autre app (DAVx⁵ pour un Nextcloud, par exemple).

Ce que l'utilisateur fait avec :
1. voir ce qui l'attend, jour après jour (Agenda) ;
2. voir la charge d'une semaine et le détail d'un jour (Semaine) ;
3. voir un mois entier et le détail d'un jour (Mois) ;
4. ouvrir un événement, en créer un, le modifier, le supprimer ;
5. recevoir ses rappels avant un événement ;
6. chercher un événement par son titre ou son lieu.

## Règles à ne jamais enfreindre
1. **Aucun accès à Internet.** L'app ne demande pas la permission réseau.
   « À propos » dit : « Rien : l'app n'a pas accès à Internet. »
2. **Elle ne touche qu'aux agendas du téléphone**, avec les permissions de
   lecture et d'écriture des agendas. Elle ne lit ni les contacts, ni la
   position, ni les fichiers.
3. **Un agenda en lecture seule reste en lecture seule** : pas de bouton
   « Modifier » ni « Supprimer » sur ses événements.
4. **Rien n'est supprimé sans une question** : « Supprimer cet événement ? »,
   puis la conséquence. Pour un événement répété, trois choix : « Seulement
   celui-ci », « Celui-ci et les suivants », « Tous ».
5. **Elle n'envoie aucune invitation ni aucun mail.** Les invités d'un
   événement sont affichés, jamais prévenus par l'app.
6. **Un rappel ne se perd pas et ne s'affiche pas deux fois.** Les rappels
   survivent au redémarrage du téléphone. Au premier lancement, l'app dit que
   si une autre app de calendrier affiche aussi les rappels, ils apparaîtront
   en double, et comment couper ceux de l'autre app.
7. **Elle n'affirme que ce qu'elle a vérifié.** Si une écriture échoue, elle
   le dit et ne laisse pas croire que l'événement est enregistré.
8. **Données fictives** dans le dépôt, les tickets, les maquettes et les
   captures. Aucun secret dans le dépôt.

## Technique
- Kotlin, Jetpack Compose, Material 3, avec le kit en sous-module Git
  (`kit-base` et `kit-compose`).
- Android 10 au minimum.
- Les événements viennent du calendrier du téléphone (le « Calendar
  Provider » d'Android). L'app n'a pas de base de données à elle, seulement
  ses réglages.
- Les heures suivent le fuseau horaire du téléphone.
- Les rappels : l'app écoute l'annonce de rappel du calendrier du téléphone,
  affiche une notification, et se réarme après un redémarrage. Elle demande la
  permission d'afficher des notifications au moment où elle en a besoin, avec
  une phrase qui dit pourquoi.
- Les calculs (placement des blocs de la semaine, semaines d'un mois, choix
  des points de couleur, événements sur plusieurs jours) sont du code sans
  écran, couvert par des tests.

### Couleurs des événements
- Mode « De l'app » : chaque agenda reçoit l'un des six accents du kit,
  d'abord le plus proche de sa couleur d'origine ; l'utilisateur peut le
  changer dans « Agendas affichés ». Le nom de l'agenda est toujours écrit, la
  couleur n'est jamais seule.
- Mode « Des agendas » : la barre, les blocs et les points prennent la couleur
  de l'agenda. Si elle se voit mal sur le fond (moins de 3:1), l'app
  l'éclaircit en thème sombre ou la fonce en thème clair. Le nom de l'agenda
  s'écrit en gris.
- Un titre d'événement n'est jamais écrit dans la couleur de l'événement.

## Vie privée
Rien ne sort du téléphone. L'app lit et écrit dans les agendas du téléphone,
et c'est tout. Aucun compte, aucun pistage, aucune publicité.

## Compilation
La fabrication commune du kit (`fabriquer-apk.yml`), appelée depuis le workflow
de ce dépôt : un APK d'essai par demande de fusion, un APK signé
`MardiMcFly.apk` à chaque fusion. Version de départ : 0.1.

## Écrans
Les maquettes validées sont dans [`maquettes/`](maquettes). Elles font foi
pour les tailles, les espacements et les textes.

### Les trois vues (barre d'onglets en bas : Agenda · Semaine · Mois)
- **Agenda** (`01-agenda`) : le premier onglet, le seul qui porte l'icône, le
  nom de l'app, la loupe et la roue dentée. Les jours à la suite ; la date en
  colonne à gauche ; le jour courant sur fond teinté, avec « Aujourd'hui ·
  4 événements » et une ligne à l'heure qu'il est.
- **Semaine** (`02-semaine`) : en haut « Juin 2026 », le numéro de semaine, la
  pastille « Aujourd'hui » et la loupe. Une carte avec les sept jours et une
  mini-grille de blocs de couleur sans texte. Dessous, la liste du jour
  sélectionné.
- **Mois** (`03-mois`) : en haut « Juin 2026 », la pastille « Aujourd'hui » et
  la loupe. Une carte avec le mois en points de couleur ; la semaine du jour
  sélectionné est dépliée et montre les titres sur deux lignes, trois par jour
  puis « +1 ». Dessous, la liste du jour sélectionné.

### Comportements arrêtés
- L'app se rouvre sur la dernière vue utilisée. Pas de réglage pour ça.
- La roue dentée n'est que sur l'onglet Agenda.
- Un appui sur un jour le sélectionne. Un second appui sur le jour déjà
  sélectionné ouvre la vue Semaine à ce jour depuis Mois.
- Un balayage sur la grille change de semaine ou de mois ; le mois avance
  page par page.
- Un appui long sur un jour de la mini-grille crée un événement ce jour-là, à
  l'heure touchée arrondie à 30 minutes. La même action existe sans appui
  long : le bouton « + Ajouter ».
- « Aujourd'hui » ramène à la date du jour et la sélectionne.
- La vue Semaine montre toujours sept jours et toujours le numéro de semaine.
  Pas de réglage pour ça.
- La barre d'onglets du bas est écrite dans cette app, pas dans le kit.
- Un jour sans événement : « Rien de prévu ce jour-là. », le prochain
  événement s'il y en a un, et un bouton « Ajouter un événement ».

### Détail d'un événement (`06-detail`)
En haut : la flèche de retour, « Événement », le crayon « Modifier » et le menu
⋮ (« Partager », « Dupliquer », puis « Supprimer » en dernier). Le titre avec
la barre de couleur de l'agenda, la date et les heures, une pastille
(« Aujourd'hui · dans 20 min ») et la durée. Puis une carte : le lieu,
l'agenda, la répétition, les rappels, les invités, la note. Pas de boutons
« Oui · Peut-être · Non » : l'app ne répond pas aux invitations.

### Nouvel événement (`07-nouvel-evenement`)
Titre, « Toute la journée », début et fin (date et heure), lieu, une carte
avec Agenda, Rappel et Répétition, la note, puis le bouton principal
« Enregistrer ». La modification est le même écran, déjà rempli. Pas de saisie
rapide en une phrase.
- **Rappel** : un nouvel événement reçoit d'office un rappel « 30 min avant ».
  La liste propose : À l'heure, 10 min, 30 min, 1 h, 1 jour avant, et
  « Autre » pour saisir un délai. Plusieurs rappels possibles par événement.
- **Répétition** : Jamais, Chaque jour, Chaque semaine, Chaque mois, Chaque
  année, et « Personnaliser » (par exemple « toutes les 2 semaines, le
  mercredi, jusqu'au 30 juin »). Une répétition créée ailleurs et que l'app
  ne sait pas modifier s'affiche quand même, en toutes lettres.

### Chercher (`08-chercher`, `57-chercher-ouverture` à `59-chercher-autres-cas`)
Ouvert par la loupe. Un champ avec la loupe et une croix pour effacer, le
nombre d'événements trouvés, puis les résultats rangés par jour : « À venir »
d'abord, « Passés » ensuite. La recherche porte sur les titres et les lieux.
- À l'ouverture, le clavier s'ouvre et le milieu dit « Que cherches-tu ? ».
- Un événement répété n'apparaît qu'une fois, à sa prochaine date (la dernière
  s'il est terminé), avec « se répète ».
- Un événement de plusieurs jours apparaît une fois, à son premier jour, avec
  « Jour 1 sur 3 ». L'année n'est écrite que si ce n'est pas celle en cours.
- Un agenda caché n'est pas fouillé.

### Agendas affichés (`09-agendas-affiches`)
Les agendas rangés par compte. Chaque ligne : la couleur, le nom de l'agenda,
le nom de sa couleur (et « lecture seule » s'il l'est), un interrupteur pour
l'afficher ou le cacher. Toucher un agenda déplie les six accents sur place,
sans autre écran. Un agenda caché reste sur le téléphone.

### Avant les premiers événements
- **Premier lancement** (`10-premier-lancement`) : l'icône, le nom et la
  signature ; trois explications courtes (l'accès aux agendas, rien ne sort du
  téléphone, les rappels en double et comment couper ceux de l'autre app) ;
  le bouton principal « Autoriser l'accès aux agendas ». La permission
  d'afficher des notifications n'est pas demandée ici, mais au premier rappel.
- **Permission refusée** (`11-permission-refusee`) : une carte d'état du kit
  en haut de l'accueil, avec « Ouvrir les réglages ». Pas de bouton
  « + Ajouter ».
- **Agenda vide** (`12-agenda-vide`) : « Rien de prévu. » au milieu, et le
  seul bouton « + Ajouter ».
- **Aucun agenda** (`13-aucun-agenda`) : une carte d'état qui explique que
  l'app affiche les agendas qu'une autre app installe, avec « Vérifier à
  nouveau ». Pas de bouton « + Ajouter », puisque l'app ne crée pas d'agenda.

### À propos (`14-a-propos`)
Dans l'ordre du guide : icône, nom et signature ; Version et « Quoi de
neuf » ; « Ce que l'appli envoie sur Internet » : « Rien », « L'app n'a pas
accès à Internet. » ; Licence, Code source, Auteur, Bibliothèques ; puis les
crédits (la police Outfit, et Etar si du code en est copié).

### Rappels
- **Notification** (`15-notification-rappel`,
  `51-notification-compte-a-rebours`, `52-notification-autres-cas`) : le titre
  de l'événement, ses heures et son lieu. « dans 10 min » s'écrit en petit en
  haut, et c'est le téléphone qui le décompte. Un seul bouton : « Vu ». Pas de
  report du rappel. Toucher la notification ouvre l'événement. C'est le
  téléphone qui dessine la notification ; l'app choisit le texte et le bouton.
- Une notification pas encore vue reste là, même une fois l'événement fini :
  elle part avec « Vu », un balayage ou un appui. Au départ, un rappel sonne et
  s'affiche en bandeau ; ça se change dans les réglages du téléphone.
- **Demande des notifications** (`16-demande-notifications`,
  `53-demande-notifications-agenda`, `54-demande-notifications-semaine`) : une
  carte d'état en haut des trois vues, « Autorise les notifications pour
  recevoir tes rappels », avec le bouton « Autoriser les notifications ». Elle
  apparaît dès qu'un événement à venir a un rappel, reste tant que
  l'utilisateur n'a pas répondu et ne bloque rien. Après un refus, elle ne
  revient plus.

### Autres états
- **Chercher, sans résultat** (`17-chercher-sans-resultat`) : « Aucun
  événement trouvé. » et une phrase qui rappelle où porte la recherche.
- **Agendas affichés, couleurs des agendas**
  (`18-agendas-affiches-couleurs-des-agendas`) : la même liste avec la couleur
  d'origine de chaque agenda, sans les six accents à déplier.

Tous les écrans de l'étape 1 ont une maquette validée.

### Réglages (`04-reglages`)
Dans l'ordre du guide : Agendas (« Agendas affichés », « Couleurs des
événements »), Rappels (« Notifications » : « Autorisées » ou « Coupées »,
`55-reglages-notifications` et `56-reglages-notifications-coupees`), Affichage
(« Premier jour de la semaine » : Lundi · Dimanche), Apparence (Thème, Couleur
d'accent), Langue, L'appli (« À propos »), puis la ligne de version. La couleur d'accent se choisit sur place,
avec les sept pastilles du guide. Seuls « Agendas affichés » et « À propos »
ouvrent un autre écran de l'app ; « Notifications » ouvre la question ou les
réglages du téléphone. Les cases de choix ont la taille de l'image du guide
(`02-reglages` du kit).

### Texte agrandi (`60-semaine-mois-long` à `63-mois-texte-agrandi`)
Le texte suit la taille choisie dans le téléphone, jusqu'à 200 %, et rien n'est
coupé.
- À partir de 130 % : un titre passe à la ligne, et l'en-tête de Semaine et de
  Mois prend deux lignes.
- À partir de 150 % : dans Mois, la semaine du jour sélectionné montre des
  points comme les autres ; les titres se lisent dans la liste du jour.
- Un mois qui ne tient pas dans l'en-tête est raccourci : « Sept. 2026 ».
- Une adresse trop longue est coupée avant le nom de l'agenda, jamais lui.

### Vocabulaire, le même partout
- « agenda » : un calendrier du téléphone (Travail, Perso…).
- « événement », jamais « rendez-vous » ni « entrée ».
- « rappel » : la notification avant un événement.
- « Journée » : un événement sans heure.
- Bouton flottant : « + Ajouter ».

### Accessibilité
- Zones à toucher d'au moins 48 dp.
- Chaque jour est un bouton décrit en entier : « mercredi 17 juin,
  4 événements, sélectionné ».
- Les blocs et les points de couleur ne portent aucune information que la
  liste du jour ne dise pas en texte.
- Le texte suit la taille choisie dans le téléphone.

## Ce que l'app ne fait pas
Par rapport à Etar, laissé de côté exprès : la vue Jour seule, le mode
tablette à plusieurs panneaux, le calendrier lunaire, les réponses rapides par
mail, l'envoi de mails aux invités, la création d'agendas locaux. À revoir
seulement si l'utilisateur le demande.

## Étapes
L'utilisateur veut un minimum d'étapes : deux.

1. **Le calendrier complet.** Les trois vues, le détail d'un événement, créer,
   modifier et supprimer, les rappels, la recherche, les réglages et « À
   propos ». Terminée quand l'utilisateur peut désinstaller Etar sans rien
   perdre de ce qu'il utilise.
2. **Les à-côtés.** Un widget, l'icône qui affiche le jour (avec Paillasson et
   le pack Trait d'Union), l'ouverture et le partage de fichiers `.ics`.
