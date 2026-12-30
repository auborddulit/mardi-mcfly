package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Données fictives : la semaine du lundi 15 au dimanche 21 juin 2026, à Paris. */
class SemaineTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val lundi15 = LocalDate.of(2026, 6, 15)
    private var numero = 0L

    private fun jour(n: Int) = LocalDate.of(2026, 6, n)
    private fun h(heures: Int, minutes: Int = 0) = LocalTime.of(heures, minutes)
    private fun m(heures: Int, minutes: Int = 0) = heures * 60 + minutes

    private fun evenement(titre: String, jourDebut: Int, debut: LocalTime, jourFin: Int, fin: LocalTime) = Occurrence(
        idEvenement = ++numero,
        debut = LocalDateTime.of(jour(jourDebut), debut).atZone(paris).toInstant().toEpochMilli(),
        fin = LocalDateTime.of(jour(jourFin), fin).atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = titre, lieu = "", idAgenda = 1,
    )

    private fun journee(titre: String, premier: Int, dernier: Int = premier) = Occurrence(
        idEvenement = ++numero,
        debut = jour(premier).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = jour(dernier).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = titre, lieu = "", idAgenda = 1,
    )

    /** Les blocs d'un jour, écrits « titre début-fin colonne/colonnes », dans l'ordre de dessin. */
    private fun blocs(jour: Int, vararg o: Occurrence): List<String> =
        placerLesBlocs(o.mapNotNull { partHoraire(it, paris, jour(jour)) })
            .map { "${it.occurrence.titre} ${it.debut}-${it.fin} ${it.colonne + 1}/${it.colonnes}" }

    // ----- La semaine et son numéro

    @Test fun `la semaine du mercredi 17 juin commence le lundi 15`() {
        assertEquals(lundi15, premierJourDeLaSemaine(jour(17)))
        assertEquals(lundi15, premierJourDeLaSemaine(jour(15)))
        assertEquals(lundi15, premierJourDeLaSemaine(jour(21)))
        assertEquals(jour(22), premierJourDeLaSemaine(jour(22)))
    }

    @Test fun `une semaine qui commence le dimanche porte le numero de son lundi`() {
        // Du dimanche 14 au samedi 20 juin 2026 : le lundi 15 est en semaine 25.
        assertEquals(25, numeroDeSemaine(jour(14)))
        assertEquals(26, numeroDeSemaine(jour(21)))
        // Autour du nouvel an : le dimanche 27 décembre 2026 ouvre la semaine 53, le dimanche 3 janvier 2027 la semaine 1.
        assertEquals(53, numeroDeSemaine(LocalDate.of(2026, 12, 27)))
        assertEquals(1, numeroDeSemaine(LocalDate.of(2027, 1, 3)))
        assertEquals(1, numeroDeSemaine(LocalDate.of(2025, 12, 28)))
    }

    @Test fun `avec le dimanche en premier, la semaine du mercredi 17 commence le dimanche 14`() {
        assertEquals(jour(14), premierJourDeLaSemaine(jour(17), DayOfWeek.SUNDAY))
        assertEquals(jour(21), premierJourDeLaSemaine(jour(21), DayOfWeek.SUNDAY))
    }

    @Test fun `le lundi 15 juin 2026 ouvre la semaine 25`() {
        assertEquals(25, numeroDeSemaine(lundi15))
    }

    @Test fun `le numero de semaine suit la regle du premier jeudi autour du nouvel an`() {
        // Le 1er janvier 2026 est un jeudi : sa semaine, qui commence le lundi 29 décembre 2025, est la semaine 1.
        assertEquals(1, numeroDeSemaine(LocalDate.of(2025, 12, 29)))
        // 2026 a 53 semaines : celle du lundi 28 décembre 2026 est la 53, la suivante la 1.
        assertEquals(53, numeroDeSemaine(LocalDate.of(2026, 12, 28)))
        assertEquals(1, numeroDeSemaine(LocalDate.of(2027, 1, 4)))
        // Le 1er janvier 2027 est un vendredi : il reste dans la semaine 53 de 2026.
        assertEquals(53, numeroDeSemaine(premierJourDeLaSemaine(LocalDate.of(2027, 1, 1))))
    }

    // ----- La part d'un événement dans un jour

    @Test fun `un evenement dans la journee donne ses minutes depuis minuit`() {
        val p = partHoraire(evenement("Point d'équipe", 17, h(9), 17, h(9, 30)), paris, jour(17))!!
        assertEquals(m(9), p.debut)
        assertEquals(m(9, 30), p.fin)
    }

    @Test fun `un evenement n'a pas de part les autres jours`() {
        val o = evenement("Point d'équipe", 17, h(9), 17, h(9, 30))
        assertNull(partHoraire(o, paris, jour(16)))
        assertNull(partHoraire(o, paris, jour(18)))
    }

    @Test fun `un evenement Journee n'a pas de bloc dans la grille`() {
        assertNull(partHoraire(journee("Anniversaire de Léa", 17), paris, jour(17)))
    }

    @Test fun `un train de nuit est coupe a minuit, une part par jour`() {
        val train = evenement("Train de nuit", 18, h(22), 19, h(7, 30))
        val soir = partHoraire(train, paris, jour(18))!!
        val matin = partHoraire(train, paris, jour(19))!!
        assertEquals(m(22) to MINUTES_PAR_JOUR, soir.debut to soir.fin)
        assertEquals(0 to m(7, 30), matin.debut to matin.fin)
    }

    @Test fun `un evenement de trois jours occupe tout le jour du milieu`() {
        val stage = evenement("Stage", 16, h(14), 18, h(12))
        val milieu = partHoraire(stage, paris, jour(17))!!
        assertEquals(0 to MINUTES_PAR_JOUR, milieu.debut to milieu.fin)
    }

    @Test fun `un evenement qui finit a minuit pile va jusqu'en bas et ne deborde pas`() {
        val concert = evenement("Concert", 17, h(21), 18, h(0))
        val p = partHoraire(concert, paris, jour(17))!!
        assertEquals(m(21) to MINUTES_PAR_JOUR, p.debut to p.fin)
        assertNull(partHoraire(concert, paris, jour(18)))
    }

    @Test fun `un evenement sans duree garde son heure`() {
        val p = partHoraire(evenement("Départ", 17, h(15), 17, h(15)), paris, jour(17))!!
        assertEquals(m(15) to m(15), p.debut to p.fin)
        val minuit = partHoraire(evenement("Minuit", 17, h(0), 17, h(0)), paris, jour(17))!!
        assertEquals(0 to 0, minuit.debut to minuit.fin)
    }

    // ----- Le placement des blocs

    @Test fun `des evenements qui ne se touchent pas prennent toute la largeur`() {
        assertEquals(
            listOf("Point 540-570 1/1", "Revue 600-690 1/1"),
            blocs(17, evenement("Revue", 17, h(10), 17, h(11, 30)), evenement("Point", 17, h(9), 17, h(9, 30))),
        )
    }

    @Test fun `deux evenements qui se suivent sans se chevaucher ne se partagent pas la colonne`() {
        assertEquals(
            listOf("A 540-600 1/1", "B 600-660 1/1"),
            blocs(17, evenement("A", 17, h(9), 17, h(10)), evenement("B", 17, h(10), 17, h(11))),
        )
    }

    @Test fun `deux evenements en meme temps sont cote a cote, le premier commence a gauche`() {
        assertEquals(
            listOf("Revue 600-690 1/2", "Entretien 630-720 2/2"),
            blocs(17, evenement("Entretien", 17, h(10, 30), 17, h(12)), evenement("Revue", 17, h(10), 17, h(11, 30))),
        )
    }

    @Test fun `a la meme heure de debut, le plus long est a gauche`() {
        assertEquals(
            listOf("Long 600-720 1/2", "Court 600-630 2/2"),
            blocs(17, evenement("Court", 17, h(10), 17, h(10, 30)), evenement("Long", 17, h(10), 17, h(12))),
        )
    }

    @Test fun `trois evenements en meme temps font trois colonnes`() {
        assertEquals(
            listOf("A 600-720 1/3", "B 610-720 2/3", "C 620-720 3/3"),
            blocs(
                17, evenement("A", 17, h(10), 17, h(12)), evenement("B", 17, h(10, 10), 17, h(12)),
                evenement("C", 17, h(10, 20), 17, h(12)),
            ),
        )
    }

    @Test fun `une chaine de chevauchements reprend la colonne liberee`() {
        // A et B se chevauchent, B et C aussi, mais C commence après la fin de A : il reprend sa colonne.
        assertEquals(
            listOf("A 600-690 1/2", "B 630-720 2/2", "C 705-780 1/2"),
            blocs(
                17, evenement("A", 17, h(10), 17, h(11, 30)), evenement("B", 17, h(10, 30), 17, h(12)),
                evenement("C", 17, h(11, 45), 17, h(13)),
            ),
        )
    }

    @Test fun `un long evenement et un court dedans sont cote a cote`() {
        assertEquals(
            listOf("Conférence 630-1020 1/2", "Appel 840-900 2/2"),
            blocs(18, evenement("Conférence", 18, h(10, 30), 18, h(17)), evenement("Appel", 18, h(14), 18, h(15))),
        )
    }

    @Test fun `apres un groupe, l'evenement suivant reprend toute la largeur`() {
        assertEquals(
            listOf("A 600-660 1/2", "B 600-660 2/2", "C 900-960 1/1"),
            blocs(
                17, evenement("A", 17, h(10), 17, h(11)), evenement("B", 17, h(10), 17, h(11)),
                evenement("C", 17, h(15), 17, h(16)),
            ),
        )
    }

    @Test fun `un evenement tres court est dessine sur une demi-heure`() {
        assertEquals(listOf("Départ 900-930 1/1"), blocs(17, evenement("Départ", 17, h(15), 17, h(15))))
        assertEquals(listOf("Appel 900-930 1/1"), blocs(17, evenement("Appel", 17, h(15), 17, h(15, 5))))
    }

    @Test fun `un evenement court ne se dessine pas sur le suivant`() {
        // « Appel » dure cinq minutes mais se dessine jusqu'à 15:30 : « Point », à 15:15, se met à côté.
        assertEquals(
            listOf("Appel 900-930 1/2", "Point 915-960 2/2"),
            blocs(17, evenement("Appel", 17, h(15), 17, h(15, 5)), evenement("Point", 17, h(15, 15), 17, h(16))),
        )
    }

    @Test fun `un evenement court juste avant minuit reste dans la grille`() {
        assertEquals(listOf("Rappel 1410-1440 1/1"), blocs(17, evenement("Rappel", 17, h(23, 50), 17, h(23, 55))))
    }

    @Test fun `un jour sans evenement n'a pas de bloc`() {
        assertEquals(emptyList<String>(), blocs(17))
    }

    // ----- Les heures de la grille

    private fun plage(vararg o: Occurrence): PlageHoraire =
        semaine(o.toList(), paris, lundi15).heures

    @Test fun `la grille montre 8 h a 20 h une semaine ordinaire`() {
        assertEquals(PlageHoraire(8, 20), plage(evenement("Point", 17, h(9), 17, h(9, 30)), evenement("Sport", 17, h(18), 17, h(19))))
    }

    @Test fun `la grille montre 8 h a 20 h une semaine vide`() {
        assertEquals(PlageHoraire(8, 20), plage())
        assertEquals(12, plage().heures)
    }

    @Test fun `un evenement qui commence a 8 h et un qui finit a 20 h ne changent rien`() {
        assertEquals(PlageHoraire(8, 20), plage(evenement("Tôt", 15, h(8), 15, h(9)), evenement("Tard", 19, h(19), 19, h(20))))
    }

    @Test fun `la grille s'etire vers le matin jusqu'a l'heure paire d'avant`() {
        assertEquals(PlageHoraire(6, 20), plage(evenement("Piscine", 15, h(6, 30), 15, h(7, 30))))
        assertEquals(PlageHoraire(6, 20), plage(evenement("Piscine", 15, h(7), 15, h(7, 45))))
        assertEquals(PlageHoraire(4, 20), plage(evenement("Avion", 15, h(5, 59), 15, h(9))))
    }

    @Test fun `la grille s'etire vers le soir jusqu'a l'heure paire d'apres`() {
        assertEquals(PlageHoraire(8, 22), plage(evenement("Dîner", 19, h(20), 19, h(21, 30))))
        assertEquals(PlageHoraire(8, 22), plage(evenement("Dîner", 19, h(20), 19, h(22))))
        assertEquals(PlageHoraire(8, 24), plage(evenement("Concert", 19, h(21), 19, h(22, 15))))
    }

    @Test fun `un train de nuit etire la grille jusqu'a son depart et son arrivee, pas sur toute la nuit`() {
        // Maquette 23 : départ à 22:00, arrivée à 07:30 le lendemain. La grille montre 6 h – 24 h.
        assertEquals(PlageHoraire(6, 24), plage(evenement("Train de nuit", 18, h(22), 19, h(7, 30))))
    }

    @Test fun `un evenement qui arrive a une heure paire le lendemain reste visible`() {
        // Arrivée à 06:00 pile : la grille commence à 4 h pour montrer la fin du trajet.
        assertEquals(PlageHoraire(4, 24), plage(evenement("Train de nuit", 18, h(22), 19, h(6))))
    }

    @Test fun `le jour du milieu d'un evenement de trois jours n'etire pas la grille`() {
        // Le stage va du mardi 14:00 au jeudi 12:00 : son début et sa fin sont déjà entre 8 h et 20 h.
        assertEquals(PlageHoraire(8, 20), plage(evenement("Stage", 16, h(14), 18, h(12))))
        // Du mardi 06:00 au jeudi 21:30 : seuls ce début et cette fin étirent la grille.
        assertEquals(PlageHoraire(6, 22), plage(evenement("Stage", 16, h(6), 18, h(21, 30))))
        assertEquals(PlageHoraire(8, 20), plage(evenement("Stage", 14, h(14), 16, h(12))))
    }

    @Test fun `un evenement qui finit vraiment a minuit etire la grille jusqu'a 24 h`() {
        assertEquals(PlageHoraire(8, 24), plage(evenement("Concert", 17, h(21), 18, h(0))))
    }

    @Test fun `les parts d'un train de nuit savent qu'elles continuent ou qu'elles viennent de la veille`() {
        val train = evenement("Train de nuit", 18, h(22), 19, h(7, 30))
        val soir = partHoraire(train, paris, jour(18))!!
        val matin = partHoraire(train, paris, jour(19))!!
        assertEquals(false to true, soir.commenceAvant to soir.finitApres)
        assertEquals(true to false, matin.commenceAvant to matin.finitApres)
        val concert = partHoraire(evenement("Concert", 17, h(21), 18, h(0)), paris, jour(17))!!
        assertEquals(false to false, concert.commenceAvant to concert.finitApres)
    }

    @Test fun `les evenements des autres semaines n'etirent pas la grille`() {
        assertEquals(PlageHoraire(8, 20), plage(evenement("Piscine", 22, h(6, 30), 22, h(7, 30)), evenement("Concert", 14, h(21), 14, h(23))))
    }

    @Test fun `les evenements Journee n'etirent pas la grille`() {
        assertEquals(PlageHoraire(8, 20), plage(journee("Vacances", 20, 22)))
    }

    @Test fun `un evenement court en fin de soiree etire la grille jusqu'a son dessin`() {
        // 21:50 – 21:55 se dessine jusqu'à 22:20 : la grille va jusqu'à 24 h pour le montrer en entier.
        assertEquals(PlageHoraire(8, 24), plage(evenement("Rappel", 17, h(21, 50), 17, h(21, 55))))
    }

    // ----- Les événements « Journée »

    @Test fun `un evenement Journee de trois jours est sous chacune de ses dates`() {
        val vacances = journee("Vacances à Annecy", 20, 22)
        val s = semaine(listOf(vacances), paris, lundi15)
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 1), s.jours.map { it.journees.size })
        assertEquals(1, semaine(listOf(vacances), paris, jour(22)).jours[0].journees.size)
        assertEquals(0, semaine(listOf(vacances), paris, jour(22)).jours[1].journees.size)
    }

    @Test fun `plusieurs evenements Journee gardent le meme ordre d'un jour a l'autre`() {
        val vacances = journee("Vacances à Annecy", 20, 21)
        val fete = journee("Fête de la musique", 21)
        val anniversaire = journee("Anniversaire", 21)
        val dimanche = journeesDuJour(listOf(fete, anniversaire, vacances), paris, jour(21))
        // Le plus ancien d'abord, puis par titre.
        assertEquals(listOf("Vacances à Annecy", "Anniversaire", "Fête de la musique"), dimanche.map { it.titre })
        assertEquals(listOf("Vacances à Annecy"), journeesDuJour(listOf(fete, anniversaire, vacances), paris, jour(20)).map { it.titre })
    }

    // ----- La semaine entière

    private val semaineDeLaMaquette = listOf(
        evenement("Point d'équipe", 17, h(9), 17, h(9, 30)),
        evenement("Revue de sprint", 17, h(10), 17, h(11, 30)),
        evenement("Appel fournisseur", 17, h(15), 17, h(15, 30)),
        evenement("Sport", 17, h(18), 17, h(19)),
        evenement("Conférence Mobilis", 18, h(10, 30), 18, h(17)),
        journee("Fête de la musique", 21),
    )

    @Test fun `la semaine de la maquette a sept jours, du lundi 15 au dimanche 21`() {
        val s = semaine(semaineDeLaMaquette, paris, lundi15)
        assertEquals(25, s.numero)
        assertEquals((15..21).map { jour(it) }, s.jours.map { it.jour })
        assertEquals(listOf(0, 0, 4, 1, 0, 0, 1), s.jours.map { it.lignes.size })
        assertEquals(listOf(0, 0, 4, 1, 0, 0, 0), s.jours.map { it.blocs.size })
    }

    @Test fun `le mercredi de la maquette compte 3 h 30 d'evenements`() {
        val mercredi = semaine(semaineDeLaMaquette, paris, lundi15).jour(jour(17))!!
        assertEquals(210, mercredi.minutes)
        assertEquals(listOf("Point d'équipe", "Revue de sprint", "Appel fournisseur", "Sport"), mercredi.lignes.map { it.occurrence.titre })
    }

    @Test fun `un evenement Journee compte dans la liste, pas dans le temps occupe`() {
        val dimanche = semaine(semaineDeLaMaquette, paris, lundi15).jour(jour(21))!!
        assertEquals(1, dimanche.lignes.size)
        assertEquals(0, dimanche.minutes)
    }

    @Test fun `le temps occupe d'un train de nuit est partage entre les deux jours`() {
        val s = semaine(listOf(evenement("Train de nuit", 18, h(22), 19, h(7, 30))), paris, lundi15)
        assertEquals(120, s.jour(jour(18))!!.minutes)
        assertEquals(450, s.jour(jour(19))!!.minutes)
    }

    @Test fun `un jour hors de la semaine n'y est pas`() {
        assertNull(semaine(semaineDeLaMaquette, paris, lundi15).jour(jour(22)))
    }

    // ----- Le prochain événement, pour un jour sans rien

    @Test fun `le prochain evenement apres un jour vide est le premier du premier jour suivant`() {
        val brunch = evenement("Brunch", 21, h(11, 30), 21, h(13))
        val balade = evenement("Balade", 21, h(15), 21, h(17))
        val lundi = evenement("Point d'équipe", 22, h(9), 22, h(9, 30))
        val l = prochaineLigne(listOf(lundi, balade, brunch), paris, jour(20), jour(30))!!
        assertEquals("Brunch", l.occurrence.titre)
        assertEquals(jour(21), l.jour)
    }

    @Test fun `le prochain evenement ne peut pas etre le jour meme ni avant`() {
        val hier = evenement("Hier", 19, h(9), 19, h(10))
        val jourMeme = evenement("Jour même", 20, h(9), 20, h(10))
        assertNull(prochaineLigne(listOf(hier, jourMeme), paris, jour(20), jour(30)))
    }

    @Test fun `un evenement Journee passe avant un evenement a heures du meme jour`() {
        val brunch = evenement("Brunch", 21, h(11, 30), 21, h(13))
        val fete = journee("Fête de la musique", 21)
        assertEquals("Fête de la musique", prochaineLigne(listOf(brunch, fete), paris, jour(20), jour(30))!!.occurrence.titre)
    }

    @Test fun `pas de prochain evenement au-dela de la periode cherchee`() {
        assertNull(prochaineLigne(listOf(evenement("Loin", 29, h(9), 29, h(10))), paris, jour(20), jour(28)))
        assertNull(prochaineLigne(emptyList(), paris, jour(20), jour(30)))
    }

    // ----- L'heure touchée par un appui long

    @Test fun `l'heure touchee s'arrondit a la demi-heure la plus proche`() {
        val grille = PlageHoraire(8, 20)
        assertEquals(LocalTime.of(8, 0), grille.heureTouchee(0f))
        assertEquals(LocalTime.of(14, 0), grille.heureTouchee(0.5f))
        // 12 h de grille : un douzième par heure. 9:10 donne 9:00, 9:20 donne 9:30.
        assertEquals(LocalTime.of(9, 0), grille.heureTouchee((60 + 10) / 720f))
        assertEquals(LocalTime.of(9, 30), grille.heureTouchee((60 + 20) / 720f))
        assertEquals(LocalTime.of(20, 0), grille.heureTouchee(1f))
    }

    @Test fun `l'heure touchee suit une grille etiree, et reste dans la journee`() {
        assertEquals(LocalTime.of(6, 0), PlageHoraire(6, 20).heureTouchee(0f))
        assertEquals(LocalTime.of(13, 0), PlageHoraire(6, 20).heureTouchee(0.5f))
        // Tout en bas d'une grille qui va jusqu'à minuit : 23:30, pas le lendemain.
        assertEquals(LocalTime.of(23, 30), PlageHoraire(0, 24).heureTouchee(1f))
        assertEquals(LocalTime.of(0, 0), PlageHoraire(0, 24).heureTouchee(0f))
        // Un doigt qui déborde de la grille ne sort pas de ses heures.
        assertEquals(LocalTime.of(8, 0), PlageHoraire(8, 20).heureTouchee(-0.2f))
        assertEquals(LocalTime.of(20, 0), PlageHoraire(8, 20).heureTouchee(1.3f))
    }
}
