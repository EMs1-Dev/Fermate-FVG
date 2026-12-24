package app.busstops.fvg.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import app.busstops.fvg.data.Mode

val Mode.icon: ImageVector
    get() = when (this) {
        Mode.Bus -> Icons.Filled.DirectionsBus
        Mode.Tram -> Icons.Filled.Tram
        Mode.Boat -> Icons.Filled.DirectionsBoat
    }

/** Icone tra cui scegliere per una fermata preferita. Il nome della costante viene salvato: non rinominarla. */
enum class StopIcon(val label: String, val icon: ImageVector) {
    Bus("Autobus", Icons.Filled.DirectionsBus),
    Tram("Tram", Icons.Filled.Tram),
    Boat("Battello", Icons.Filled.DirectionsBoat),
    Train("Treno", Icons.Filled.Train),
    Airport("Aeroporto", Icons.Filled.Flight),
    Parking("Parcheggio", Icons.Filled.LocalParking),
    Home("Casa", Icons.Filled.Home),
    Work("Lavoro", Icons.Filled.Work),
    School("Scuola", Icons.Filled.School),
    University("Università", Icons.Filled.AccountBalance),
    Library("Biblioteca", Icons.Filled.LocalLibrary),
    Friends("Amici", Icons.Filled.Group),
    Family("Famiglia", Icons.Filled.FamilyRestroom),
    Star("Stella", Icons.Filled.Star),
    Heart("Cuore", Icons.Filled.Favorite),
    Shopping("Spesa", Icons.Filled.ShoppingCart),
    Shop("Negozio", Icons.Filled.Store),
    Restaurant("Ristorante", Icons.Filled.Restaurant),
    Cafe("Bar", Icons.Filled.LocalCafe),
    Nightlife("Locale", Icons.Filled.LocalBar),
    Cinema("Cinema", Icons.Filled.Movie),
    Music("Musica", Icons.Filled.MusicNote),
    Hospital("Ospedale", Icons.Filled.LocalHospital),
    Pharmacy("Farmacia", Icons.Filled.LocalPharmacy),
    Gym("Palestra", Icons.Filled.FitnessCenter),
    Football("Calcio", Icons.Filled.SportsSoccer),
    Pool("Piscina", Icons.Filled.Pool),
    Beach("Mare", Icons.Filled.BeachAccess),
    Park("Parco", Icons.Filled.Park),
    Mountain("Montagna", Icons.Filled.Terrain),
    Church("Chiesa", Icons.Filled.Church),
    Pets("Animali", Icons.Filled.Pets),
    ;

    companion object {
        fun of(name: String?): StopIcon? = entries.find { it.name == name }
    }
}
