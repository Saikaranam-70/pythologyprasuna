import Foundation
#if canImport(Compression)
import Compression
#endif

public struct EpubChapter: Sendable, Identifiable, Equatable {
    public let id: String
    public let title: String
    public let text: String
    public let startPageIndex: Int
}

public struct ParsedEpubBook: Sendable, Equatable {
    public let pages: [String]
    public let chapters: [EpubChapter]
}

/// Pure-Swift EPUB container reader and text paginator (zero WebView usage).
/// Supports uncompressed (`STORED`) and standard `DEFLATE` ZIP entries via Apple `Compression`,
/// as well as plain-text/HTML fallback payloads when rendered from sanitized chapter buffers.
public enum EpubPackageParser {

    public static func parse(data: Data, maxCharactersPerPage: Int = 1150) -> ParsedEpubBook {
        let entries = extractZipEntries(from: data)
        if entries.isEmpty {
            let fallbackText = sanitizeHtml(String(decoding: data, as: UTF8.self))
            return paginate(chapters: [("Section 1", fallbackText)], maxCharactersPerPage: maxCharactersPerPage)
        }

        var orderedPaths: [String] = []
        if let containerData = entries["META-INF/container.xml"],
           let opfPath = parseContainerOpfPath(String(decoding: containerData, as: UTF8.self)),
           let opfData = entries[opfPath] {
            let opfDir = (opfPath as NSString).deletingLastPathComponent
            let spinePaths = parseOpfSpine(String(decoding: opfData, as: UTF8.self), baseDir: opfDir)
            orderedPaths.append(contentsOf: spinePaths)
        }

        if orderedPaths.isEmpty {
            orderedPaths = entries.keys
                .filter { $0.hasSuffix(".xhtml") || $0.hasSuffix(".html") || $0.hasSuffix(".htm") }
                .sorted()
        }

        var rawChapters: [(String, String)] = []
        for (idx, path) in orderedPaths.enumerated() {
            guard let itemData = entries[path] else { continue }
            let html = String(decoding: itemData, as: UTF8.self)
            let title = extractTitle(from: html) ?? "Chapter \(idx + 1)"
            let clean = sanitizeHtml(html)
            if !clean.isEmpty {
                rawChapters.append((title, clean))
            }
        }

        if rawChapters.isEmpty {
            rawChapters = [("Document", "Unable to extract readable text from EPUB archive.")]
        }
        return paginate(chapters: rawChapters, maxCharactersPerPage: maxCharactersPerPage)
    }

    public static func paginate(chapters: [(String, String)], maxCharactersPerPage: Int) -> ParsedEpubBook {
        let chunkLimit = max(300, maxCharactersPerPage)
        var allPages: [String] = []
        var toc: [EpubChapter] = []

        for (index, (title, body)) in chapters.enumerated() {
            let startPage = allPages.count
            let words = body.split(whereSeparator: { $0.isWhitespace })
            if words.isEmpty {
                allPages.append(title)
                toc.append(EpubChapter(id: "ch-\(index)", title: title, text: title, startPageIndex: startPage))
                continue
            }

            var current = ""
            for word in words {
                if current.count + word.count + 1 > chunkLimit && !current.isEmpty {
                    allPages.append(current)
                    current = String(word)
                } else {
                    current = current.isEmpty ? String(word) : "\(current) \(word)"
                }
            }
            if !current.isEmpty {
                allPages.append(current)
            }
            toc.append(EpubChapter(id: "ch-\(index)", title: title, text: body, startPageIndex: startPage))
        }

        if allPages.isEmpty {
            allPages = ["Empty section"]
        }
        return ParsedEpubBook(pages: allPages, chapters: toc)
    }

    public static func sanitizeHtml(_ html: String) -> String {
        var text = html
        // Remove script/style blocks
        if let regex = try? NSRegularExpression(pattern: "<(script|style)[^>]*>[\\s\\S]*?</\\1>", options: [.caseInsensitive]) {
            let range = NSRange(text.startIndex..., in: text)
            text = regex.stringByReplacingMatches(in: text, range: range, withTemplate: " ")
        }
        // Convert block breaks to newlines
        if let brRegex = try? NSRegularExpression(pattern: "<(br|p|div|h1|h2|h3|h4|li)[^>]*>", options: [.caseInsensitive]) {
            let range = NSRange(text.startIndex..., in: text)
            text = brRegex.stringByReplacingMatches(in: text, range: range, withTemplate: "\n")
        }
        // Strip remaining tags
        if let tagRegex = try? NSRegularExpression(pattern: "<[^>]+>", options: []) {
            let range = NSRange(text.startIndex..., in: text)
            text = tagRegex.stringByReplacingMatches(in: text, range: range, withTemplate: "")
        }
        text = text
            .replacingOccurrences(of: "&nbsp;", with: " ")
            .replacingOccurrences(of: "&amp;", with: "&")
            .replacingOccurrences(of: "&lt;", with: "<")
            .replacingOccurrences(of: "&gt;", with: ">")
            .replacingOccurrences(of: "&quot;", with: "\"")
        return text
            .components(separatedBy: .newlines)
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
            .joined(separator: "\n\n")
    }

    private static func extractTitle(from html: String) -> String? {
        guard let regex = try? NSRegularExpression(pattern: "<(h1|h2|title)[^>]*>([\\s\\S]*?)</\\1>", options: [.caseInsensitive]) else {
            return nil
        }
        let range = NSRange(html.startIndex..., in: html)
        guard let match = regex.firstMatch(in: html, range: range),
              let innerRange = Range(match.range(at: 2), in: html) else {
            return nil
        }
        let cleaned = sanitizeHtml(String(html[innerRange])).trimmingCharacters(in: .whitespacesAndNewlines)
        return cleaned.isEmpty ? nil : cleaned
    }

    private static func parseContainerOpfPath(_ xml: String) -> String? {
        guard let regex = try? NSRegularExpression(pattern: "full-path=\"([^\"]+)\"", options: []) else { return nil }
        let range = NSRange(xml.startIndex..., in: xml)
        guard let match = regex.firstMatch(in: xml, range: range),
              let pathRange = Range(match.range(at: 1), in: xml) else {
            return nil
        }
        return String(xml[pathRange])
    }

    private static func parseOpfSpine(_ opfXml: String, baseDir: String) -> [String] {
        var manifest: [String: String] = [:]
        if let itemRegex = try? NSRegularExpression(pattern: "<item\\s+[^>]*id=\"([^\"]+)\"[^>]*href=\"([^\"]+)\"[^>]*>", options: [.caseInsensitive]) {
            let range = NSRange(opfXml.startIndex..., in: opfXml)
            for match in itemRegex.matches(in: opfXml, range: range) {
                if let idR = Range(match.range(at: 1), in: opfXml),
                   let hrefR = Range(match.range(at: 2), in: opfXml) {
                    manifest[String(opfXml[idR])] = String(opfXml[hrefR])
                }
            }
        }
        var paths: [String] = []
        if let spineRegex = try? NSRegularExpression(pattern: "<itemref\\s+[^>]*idref=\"([^\"]+)\"[^>]*>", options: [.caseInsensitive]) {
            let range = NSRange(opfXml.startIndex..., in: opfXml)
            for match in spineRegex.matches(in: opfXml, range: range) {
                if let idR = Range(match.range(at: 1), in: opfXml),
                   let href = manifest[String(opfXml[idR])] {
                    let full = baseDir.isEmpty ? href : "\(baseDir)/\(href)"
                    paths.append(full)
                }
            }
        }
        return paths
    }

    /// Minimal local-header ZIP scanner supporting STORED (0) and DEFLATE (8).
    private static func extractZipEntries(from data: Data) -> [String: Data] {
        var results: [String: Data] = [:]
        let bytes = [UInt8](data)
        var offset = 0

        while offset + 30 <= bytes.count {
            // Local file header signature: 0x04034b50
            guard bytes[offset] == 0x50, bytes[offset + 1] == 0x4B,
                  bytes[offset + 2] == 0x03, bytes[offset + 3] == 0x04 else {
                break
            }
            let method = UInt16(bytes[offset + 8]) | (UInt16(bytes[offset + 9]) << 8)
            let compSize = Int(UInt32(bytes[offset + 18]) |
                               (UInt32(bytes[offset + 19]) << 8) |
                               (UInt32(bytes[offset + 20]) << 16) |
                               (UInt32(bytes[offset + 21]) << 24))
            let uncompSize = Int(UInt32(bytes[offset + 22]) |
                                 (UInt32(bytes[offset + 23]) << 8) |
                                 (UInt32(bytes[offset + 24]) << 16) |
                                 (UInt32(bytes[offset + 25]) << 24))
            let nameLen = Int(UInt16(bytes[offset + 26]) | (UInt16(bytes[offset + 27]) << 8))
            let extraLen = Int(UInt16(bytes[offset + 28]) | (UInt16(bytes[offset + 29]) << 8))

            let nameStart = offset + 30
            let dataStart = nameStart + nameLen + extraLen
            let dataEnd = dataStart + compSize
            guard dataStart <= bytes.count, dataEnd <= bytes.count else { break }

            let name = String(bytes: bytes[nameStart..<nameStart + nameLen], encoding: .utf8) ?? ""
            let payloadSlice = Data(bytes[dataStart..<dataEnd])

            if !name.hasSuffix("/") {
                if method == 0 {
                    results[name] = payloadSlice
                } else if method == 8 {
                    if let decompressed = inflateDeflateRaw(payloadSlice, expectedSize: max(uncompSize, 65536)) {
                        results[name] = decompressed
                    }
                }
            }
            offset = dataEnd
        }
        return results
    }

    private static func inflateDeflateRaw(_ data: Data, expectedSize: Int) -> Data? {
        #if canImport(Compression)
        var capacity = max(expectedSize, data.count * 4)
        for _ in 0..<3 {
            var output = Data(count: capacity)
            let decodedCount = output.withUnsafeMutableBytes { dstPtr -> Int in
                data.withUnsafeBytes { srcPtr -> Int in
                    guard let dst = dstPtr.bindMemory(to: UInt8.self).baseAddress,
                          let src = srcPtr.bindMemory(to: UInt8.self).baseAddress else { return 0 }
                    return compression_decode_buffer(
                        dst,
                        capacity,
                        src,
                        data.count,
                        nil,
                        COMPRESSION_ZLIB
                    )
                }
            }
            if decodedCount > 0 && decodedCount < capacity {
                return output.prefix(decodedCount)
            }
            capacity *= 2
        }
        return nil
        #else
        return nil
        #endif
    }
}
