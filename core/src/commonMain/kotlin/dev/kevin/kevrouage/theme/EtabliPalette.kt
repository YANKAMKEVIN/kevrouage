package dev.kevin.kevrouage.theme

/**
 * La palette de l'habillage « Établi et plans au crayon », en ARGB : l'acier sombre de la tôle perforée,
 * le papier calque des plans, l'orange de sécurité des pièces qu'on manie, le crayon bleu des cotes, et
 * le bois huilé de l'établi. L'interface en fait ses couleurs Compose ; les contrastes sont vérifiés dans
 * les tests du moteur ([ColorVision]). [Palette] reste celle des roues et de leurs repères.
 */
object EtabliPalette {
    /** Acier de la tôle perforée (fond), ses trous et son ombre, et la face claire d'un écrou. */
    const val STEEL = 0xFF3B4046
    const val STEEL_DEEP = 0xFF2A2E33
    const val STEEL_LIGHT = 0xFF50565E
    const val STEEL_SHINE = 0xFF7D858F

    /** Papier calque des plans, sa version plus claire (cartouche), et le texte passé posé sur l'acier. */
    const val TRACING = 0xFFD8D2C2
    const val TRACING_LIGHT = 0xFFE8E3D6
    const val TRACING_FADED = 0xFFB5B0A3

    /** Orange de sécurité (l'action), et son biseau. */
    const val SAFETY = 0xFFE08A1E
    const val SAFETY_DEEP = 0xFFA55F0C

    /** Crayon bleu des cotes et des traits d'axe ; sa mine appuyée pour écrire. */
    const val PENCIL = 0xFF2F6FB0
    const val PENCIL_DARK = 0xFF1F4F86

    /** Graphite : l'écriture sur le calque et sur l'orange. */
    const val GRAPHITE = 0xFF23272C
    const val GRAPHITE_SOFT = 0xFF4A4F57

    /** Bois huilé de l'établi, son fil sombre et ses taches d'huile. */
    const val OILED_WOOD = 0xFF4E3624
    const val OILED_WOOD_DEEP = 0xFF3E2A1C
    const val OIL_STAIN = 0x662A1A10

    /** Rouge des alertes (bandes de danger, faute), et le blanc écrit dessus. */
    const val ALERT = 0xFF9E2A1B
    const val WHITE = 0xFFFFFFFF

    /** Voile sous les fenêtres, et sa version opaque pour mesurer le contraste. */
    const val SCRIM = 0xCC15181C
    const val SCRIM_SOLID = 0xFF15181C
}
