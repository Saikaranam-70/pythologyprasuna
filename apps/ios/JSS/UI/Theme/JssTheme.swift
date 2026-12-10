import JSSCore
import SwiftUI

enum KqmPalette {
    static let deepRed = Color(red: 0.549, green: 0.114, blue: 0.094)       // #8C1D18
    static let richGold = Color(red: 0.773, green: 0.608, blue: 0.153)      // #C59B27
    static let royalBlue = Color(red: 0.118, green: 0.227, blue: 0.541)     // #1E3A8A
    static let deepNavy = Color(red: 0.067, green: 0.110, blue: 0.188)      // #111C30

    static let warmWhite = Color(red: 0.980, green: 0.969, blue: 0.949)     // #FAF7F2
    static let ivoryCard = Color(red: 0.953, green: 0.937, blue: 0.902)     // #F3EFE6
    static let borderNeutral = Color(red: 0.875, green: 0.847, blue: 0.800) // #DFD8CC

    static let darkBackground = Color(red: 0.051, green: 0.082, blue: 0.133)// #0D1522
    static let darkSurface = Color(red: 0.078, green: 0.122, blue: 0.192)   // #141F31
    static let darkBorder = Color(red: 0.165, green: 0.227, blue: 0.325)    // #2A3A53

    static let sepiaPaper = Color(red: 0.957, green: 0.925, blue: 0.847)    // #F4ECD8
    static let sepiaInk = Color(red: 0.231, green: 0.176, blue: 0.122)      // #3B2D1F
}

enum KqmTypography {
    static func editorialLarge() -> Font {
        .system(size: 28, weight: .bold, design: .serif)
    }

    static func editorialHeadline() -> Font {
        .system(size: 22, weight: .bold, design: .serif)
    }

    static func editorialSubhead() -> Font {
        .system(size: 18, weight: .semibold, design: .serif)
    }

    static func uiBody() -> Font {
        .system(size: 15, weight: .regular, design: .default)
    }

    static func uiLabel() -> Font {
        .system(size: 13, weight: .semibold, design: .default)
    }
}

struct ReaderThemeColors {
    let background: Color
    let ink: Color

    static func forTheme(_ theme: ReaderColorTheme) -> ReaderThemeColors {
        switch theme {
        case .light:
            return ReaderThemeColors(background: KqmPalette.warmWhite, ink: KqmPalette.deepNavy)
        case .sepia:
            return ReaderThemeColors(background: KqmPalette.sepiaPaper, ink: KqmPalette.sepiaInk)
        case .dark:
            return ReaderThemeColors(background: KqmPalette.darkBackground, ink: Color(red: 0.91, green: 0.93, blue: 0.96))
        }
    }
}
