// swift-tools-version: 5.10
import PackageDescription

let package = Package(
    name: "JSSCore",
    platforms: [
        .iOS(.v17),
        .macOS(.v14)
    ],
    products: [
        .library(
            name: "JSSCore",
            targets: ["JSSCore"]
        )
    ],
    targets: [
        .target(
            name: "JSSCore",
            path: "JSSCore/Sources"
        ),
        .testTarget(
            name: "JSSCoreTests",
            dependencies: ["JSSCore"],
            path: "JSSCore/Tests"
        )
    ]
)
