package io.github.auborddulit.mardimcfly.calcul

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Données fictives : on est le mercredi 17 juin 2026, à Paris. */
class DetailTest {
    private val paris = ZoneId.of("Europe/Paris")
    private var numero = 0L

    private fun jour(n: Int, mois: Int = 6, annee: Int = 2026) = LocalDate.of(annee, mois, n)
    private fun a(heures: Int, minutes: Int = 0, secondes: Int = 0, jour: LocalDate = jour(17)) =
        LocalDateTime.of(jour, LocalTime.of(heures, minutes, secondes))

    private fun evenement(debut: LocalDateTime, fin: LocalDateTime) = Occurrence(
        idEvenement = ++numero,
        debut = debut.atZone(paris).toInstant().toEpochMilli(),
        fin = fin.atZone(paris).toInstant().toEpochMilli(),
        journee = false, titre = "Revue de sprint", lieu = "", idAgenda = 1,
    )

    private fun journee(premier: LocalDate, dernier: LocalDate = premier) = Occurrence(
        idEvenement = ++numero,
        debut = premier.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        fin = dernier.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        journee = true, titre = "Vacances à Annecy", lieu = "", idAgenda = 1,
    )

    private val revue = evenement(a(10), a(11, 30))

    // ----- La pastille d'un événement à heures

    @Test fun `aujourd'hui dans 20 minutes, comme sur la maquette 06`() {
        assertEquals(Echeance.AujourdHuiDans(20), echeance(revue, paris, a(9, 40)))
    }

    @Test fun `plus tard dans la journee, en minutes entieres arrondies au-dessus`() {
        assertEquals(Echeance.AujourdHuiDans(180), echeance(revue, paris, a(7)))
        assertEquals(Echeance.AujourdHuiDans(20), echeance(revue, paris, a(9, 40, 30)))
        // À quelques secondes du début : « dans 1 min », jamais « dans 0 min ».
        assertEquals(Echeance.AujourdHuiDans(1), echeance(revue, paris, a(9, 59, 50)))
    }

    @Test fun `commence et pas fini, il est en cours`() {
        assertEquals(Echeance.EnCours(90), echeance(revue, paris, a(10)))
        assertEquals(Echeance.EnCours(40), echeance(revue, paris, a(10, 50)))
        assertEquals(Echeance.EnCours(1), echeance(revue, paris, a(11, 29, 30)))
    }

    @Test fun `fini aujourd'hui, la pastille est grise`() {
        assertEquals(Echeance.Terminee, echeance(revue, paris, a(11, 30)))
        assertEquals(Echeance.Terminee, echeance(revue, paris, a(23, 59)))
        assertTrue(Echeance.Terminee.passee)
    }

    @Test fun `demain, meme dans quelques minutes`() {
        assertEquals(Echeance.Demain, echeance(revue, paris, a(9, jour = jour(16))))
        val apresMinuit = evenement(a(0, 30, jour = jour(18)), a(1, 30, jour = jour(18)))
        assertEquals(Echeance.Demain, echeance(apresMinuit, paris, a(23, 50)))
    }

    @Test fun `dans quelques jours, en jours jusqu'a 13`() {
        assertEquals(Echeance.Dans(2, Unite.JOURS), echeance(revue, paris, a(23, jour = jour(15))))
        assertEquals(Echeance.Dans(4, Unite.JOURS), echeance(revue, paris, a(9, jour = jour(13))))
        assertEquals(Echeance.Dans(13, Unite.JOURS), echeance(revue, paris, a(9, jour = jour(4))))
    }

    @Test fun `de 14 a 59 jours, en semaines entieres`() {
        assertEquals(Echeance.Dans(2, Unite.SEMAINES), echeance(revue, paris, a(9, jour = jour(3))))
        assertEquals(Echeance.Dans(3, Unite.SEMAINES), echeance(revue, paris, a(9, jour = jour(27, 5))))
        // 59 jours avant le 17 juin : le 19 avril.
        assertEquals(Echeance.Dans(8, Unite.SEMAINES), echeance(revue, paris, a(9, jour = jour(19, 4))))
    }

    @Test fun `a partir de 60 jours, en mois entiers, puis en annees`() {
        // 60 jours avant le 17 juin : le 18 avril, un mois entier et 30 jours.
        assertEquals(Echeance.Dans(1, Unite.MOIS), echeance(revue, paris, a(9, jour = jour(18, 4))))
        assertEquals(Echeance.Dans(2, Unite.MOIS), echeance(revue, paris, a(9, jour = jour(17, 4))))
        assertEquals(Echeance.Dans(11, Unite.MOIS), echeance(revue, paris, a(9, jour = jour(18, 6, 2025))))
        assertEquals(Echeance.Dans(1, Unite.ANS), echeance(revue, paris, a(9, jour = jour(17, 6, 2025))))
        assertEquals(Echeance.Dans(2, Unite.ANS), echeance(revue, paris, a(9, jour = jour(1, 1, 2024))))
    }

    @Test fun `hier, puis il y a quelques jours, semaines, mois, annees`() {
        assertEquals(Echeance.Hier, echeance(revue, paris, a(0, 5, jour = jour(18))))
        assertEquals(Echeance.IlYA(4, Unite.JOURS), echeance(revue, paris, a(9, jour = jour(21))))
        assertEquals(Echeance.IlYA(2, Unite.SEMAINES), echeance(revue, paris, a(9, jour = jour(1, 7))))
        assertEquals(Echeance.IlYA(2, Unite.MOIS), echeance(revue, paris, a(9, jour = jour(17, 8))))
        assertEquals(Echeance.IlYA(1, Unite.ANS), echeance(revue, paris, a(9, jour = jour(17, 6, 2027))))
        assertTrue(Echeance.Hier.passee)
        assertTrue(Echeance.IlYA(4, Unite.JOURS).passee)
        assertFalse(Echeance.Dans(4, Unite.JOURS).passee)
    }

    // ----- Un événement à heures sur plusieurs jours

    private val trainDeNuit = evenement(a(22, jour = jour(16)), a(7, 30))

    @Test fun `un train de nuit en cours finit dans moins d'un jour`() {
        assertEquals(Echeance.EnCours(570), echeance(trainDeNuit, paris, a(22, jour = jour(16))))
        assertEquals(Echeance.EnCours(90), echeance(trainDeNuit, paris, a(6)))
    }

    @Test fun `un train de nuit arrive ce matin est termine aujourd'hui, comme sur la maquette 27`() {
        assertEquals(Echeance.Terminee, echeance(trainDeNuit, paris, a(10)))
        assertEquals(Echeance.Hier, echeance(trainDeNuit, paris, a(10, jour = jour(18))))
    }

    @Test fun `un evenement qui finit a minuit pile s'est termine la veille`() {
        val soiree = evenement(a(20, jour = jour(16)), a(0))
        assertEquals(Echeance.Hier, echeance(soiree, paris, a(0)))
        assertEquals(Echeance.Hier, echeance(soiree, paris, a(9)))
        assertEquals(Echeance.EnCours(1), echeance(soiree, paris, a(23, 59, 30, jour = jour(16))))
    }

    @Test fun `un stage de trois jours en cours dit quel jour on est`() {
        val stage = evenement(a(9, jour = jour(16)), a(17, jour = jour(18)))
        assertEquals(Echeance.EnCoursJour(1, 3), echeance(stage, paris, a(9, jour = jour(16))))
        assertEquals(Echeance.EnCoursJour(2, 3), echeance(stage, paris, a(10)))
        // Le dernier jour, il reste moins d'un jour.
        assertEquals(Echeance.EnCours(120), echeance(stage, paris, a(15, jour = jour(18))))
        assertEquals(Echeance.Terminee, echeance(stage, paris, a(17, jour = jour(18))))
    }

    @Test fun `un evenement sans duree n'est jamais en cours`() {
        val instantane = evenement(a(10), a(10))
        assertEquals(Echeance.AujourdHuiDans(1), echeance(instantane, paris, a(9, 59, 30)))
        assertEquals(Echeance.Terminee, echeance(instantane, paris, a(10)))
    }

    // ----- La pastille d'un événement « Journée »

    @Test fun `une Journee d'aujourd'hui dit seulement aujourd'hui`() {
        assertEquals(Echeance.AujourdHui, echeance(journee(jour(17)), paris, a(0)))
        assertEquals(Echeance.AujourdHui, echeance(journee(jour(17)), paris, a(23, 59)))
    }

    @Test fun `une Journee a venir ou passee compte en jours`() {
        assertEquals(Echeance.Demain, echeance(journee(jour(18)), paris, a(23, 59)))
        // La Fête de la musique du 21 juin, vue le 17 : dans 4 jours, comme sur la maquette 26.
        assertEquals(Echeance.Dans(4, Unite.JOURS), echeance(journee(jour(21)), paris, a(10)))
        assertEquals(Echeance.Hier, echeance(journee(jour(16)), paris, a(0)))
        assertEquals(Echeance.IlYA(3, Unite.JOURS), echeance(journee(jour(14)), paris, a(10)))
    }

    @Test fun `des vacances en cours disent quel jour on est`() {
        val vacances = journee(jour(16), jour(18))
        assertEquals(Echeance.EnCoursJour(1, 3), echeance(vacances, paris, a(10, jour = jour(16))))
        assertEquals(Echeance.EnCoursJour(2, 3), echeance(vacances, paris, a(10)))
        assertEquals(Echeance.EnCoursJour(3, 3), echeance(vacances, paris, a(23, 59, jour = jour(18))))
        assertEquals(Echeance.Hier, echeance(vacances, paris, a(0, jour = jour(19))))
        assertEquals(Echeance.Demain, echeance(vacances, paris, a(10, jour = jour(15))))
    }

    @Test fun `une Journee ne depend pas du fuseau horaire du telephone`() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        assertEquals(Echeance.AujourdHui, echeance(journee(jour(17)), tokyo, a(1)))
        assertEquals(Echeance.AujourdHui, echeance(journee(jour(17)), ZoneId.of("America/Los_Angeles"), a(23)))
    }

    // ----- La durée écrite

    @Test fun `la duree d'un evenement de moins d'un jour est en minutes`() {
        assertEquals(DureeEcrite.Minutes(90), dureeEcrite(revue, paris))
        assertEquals(DureeEcrite.Minutes(570), dureeEcrite(trainDeNuit, paris))
    }

    @Test fun `a partir d'un jour entier, la duree est le nombre de jours touches`() {
        assertEquals(DureeEcrite.Jours(3), dureeEcrite(evenement(a(9, jour = jour(16)), a(17, jour = jour(18))), paris))
        assertEquals(DureeEcrite.Jours(2), dureeEcrite(evenement(a(9, jour = jour(16)), a(9)), paris))
        assertEquals(DureeEcrite.Jours(3), dureeEcrite(journee(jour(20), jour(22)), paris))
    }

    @Test fun `une Journee d'un seul jour et un evenement sans duree n'ecrivent pas de duree`() {
        assertNull(dureeEcrite(journee(jour(21)), paris))
        assertNull(dureeEcrite(evenement(a(10), a(10)), paris))
    }

    // ----- Les adresses de sites

    private fun adresses(texte: String) = liens(texte).map { it.dans(texte) to it.adresse }

    @Test fun `une adresse complete est un lien`() {
        assertEquals(
            listOf("https://exemple.fr/sprint-12" to "https://exemple.fr/sprint-12"),
            adresses("Visio https://exemple.fr/sprint-12"),
        )
        assertEquals(listOf("http://exemple.fr" to "http://exemple.fr"), adresses("http://exemple.fr"))
    }

    @Test fun `un nom de site suivi d'un chemin est un lien, comme sur la maquette 06`() {
        assertEquals(listOf("exemple.fr/sprint-12" to "https://exemple.fr/sprint-12"), adresses("exemple.fr/sprint-12"))
        assertEquals(listOf("visio.exemple.fr/salle/42" to "https://visio.exemple.fr/salle/42"), adresses("Salle : visio.exemple.fr/salle/42"))
    }

    @Test fun `une adresse qui commence par www est un lien`() {
        assertEquals(listOf("www.exemple.fr" to "https://www.exemple.fr"), adresses("Voir www.exemple.fr pour le plan"))
    }

    @Test fun `la ponctuation qui suit l'adresse n'en fait pas partie`() {
        assertEquals(listOf("exemple.fr/plan" to "https://exemple.fr/plan"), adresses("Le plan est sur exemple.fr/plan."))
        assertEquals(listOf("https://exemple.fr/plan" to "https://exemple.fr/plan"), adresses("(voir https://exemple.fr/plan), merci"))
        assertEquals(listOf("https://exemple.fr/a_(b)" to "https://exemple.fr/a_(b)"), adresses("https://exemple.fr/a_(b)"))
        assertEquals(listOf("www.exemple.fr" to "https://www.exemple.fr"), adresses("« www.exemple.fr »"))
    }

    @Test fun `plusieurs adresses sont trouvees dans l'ordre, avec leur place`() {
        val texte = "Billets : exemple.fr/billets\nPlan : https://exemple.fr/plan"
        val trouves = liens(texte)
        assertEquals(listOf("exemple.fr/billets", "https://exemple.fr/plan"), trouves.map { it.dans(texte) })
        assertEquals(10, trouves[0].debut)
        assertEquals(28, trouves[0].fin)
    }

    @Test fun `une phrase ordinaire n'a pas de lien`() {
        assertEquals(emptyList<Pair<String, String>>(), adresses("Bilan du sprint 12 : démo des tickets terminés."))
        assertEquals(emptyList<Pair<String, String>>(), adresses("Rendez-vous à 9.30 devant la gare.Prendre le quai 3"))
        // Un nom de site seul n'est pas pris : trop de phrases y ressemblent.
        assertEquals(emptyList<Pair<String, String>>(), adresses("exemple.fr"))
        assertEquals(emptyList<Pair<String, String>>(), adresses("Écrire à camille@exemple.fr/secretariat"))
        assertEquals(emptyList<Pair<String, String>>(), adresses("12 rue de la République, 3e étage/porte B"))
        assertEquals(emptyList<Pair<String, String>>(), adresses(""))
    }

    // ----- Le lieu

    @Test fun `un lieu sans adresse de site reste entier`() {
        assertEquals(LieuDecoupe("Gare d'Austerlitz, 85 quai d'Austerlitz, Paris", emptyList()), decouperLeLieu(" Gare d'Austerlitz, 85 quai d'Austerlitz, Paris "))
    }

    @Test fun `le lieu de la maquette 06 donne Visio et un lien`() {
        for (lieu in listOf("Visio exemple.fr/sprint-12", "Visio\nexemple.fr/sprint-12", "Visio : exemple.fr/sprint-12", "Visio - exemple.fr/sprint-12")) {
            val decoupe = decouperLeLieu(lieu)
            assertEquals(lieu, "Visio", decoupe.endroit)
            assertEquals(lieu, listOf("https://exemple.fr/sprint-12"), decoupe.liens.map { it.adresse })
            assertEquals(lieu, "exemple.fr/sprint-12", decoupe.liens.single().dans(lieu))
        }
    }

    @Test fun `un lieu qui n'est qu'une adresse de site n'a pas d'endroit`() {
        val decoupe = decouperLeLieu("https://exemple.fr/sprint-12")
        assertEquals("", decoupe.endroit)
        assertEquals(1, decoupe.liens.size)
    }

    @Test fun `un lieu vide reste vide`() {
        assertEquals(LieuDecoupe("", emptyList()), decouperLeLieu(""))
    }
}
