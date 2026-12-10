import Foundation
import JSSCore

enum JssApiError: LocalizedError {
    case invalidUrl
    case httpError(statusCode: Int, message: String)
    case decodingFailed
    case serverRejected(String)

    var errorDescription: String? {
        switch self {
        case .invalidUrl: return "Invalid API endpoint URL."
        case .httpError(_, let message): return message
        case .decodingFailed: return "Unexpected server response format."
        case .serverRejected(let message): return message
        }
    }
}

final class JssApiClient: @unchecked Sendable {

    static let shared = JssApiClient()

    private let baseUrlString: String
    private let session: URLSession
    private let decoder = JSONDecoder()
    private let encoder = JSONEncoder()

    private init() {
        let configuredBase = (Bundle.main.object(forInfoDictionaryKey: "KQM_API_BASE_URL") as? String)?
            .trimmingCharacters(in: CharacterSet(charactersIn: "/"))
            ?? "https://api.pathologyprasunna.com/api/v1"
        self.baseUrlString = configuredBase

        let isReleaseFlag = (Bundle.main.object(forInfoDictionaryKey: "KQM_IS_RELEASE") as? String) == "YES"
        let delegate = CertificatePinningDelegate(enforcePinning: isReleaseFlag)

        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 15
        config.timeoutIntervalForResource = 45
        config.waitsForConnectivity = false
        self.session = URLSession(configuration: config, delegate: delegate, delegateQueue: nil)
    }

    func request<ResponseData: Decodable & Sendable>(
        path: String,
        method: String = "GET",
        queryItems: [URLQueryItem] = [],
        body: Encodable? = nil,
        bearerToken: String? = nil
    ) async throws -> (statusCode: Int, envelope: ApiEnvelope<ResponseData>) {
        guard var components = URLComponents(string: "\(baseUrlString)/\(path.trimmingCharacters(in: CharacterSet(charactersIn: "/")))") else {
            throw JssApiError.invalidUrl
        }
        if !queryItems.isEmpty {
            components.queryItems = queryItems.filter { $0.value != nil }
        }
        guard let url = components.url else { throw JssApiError.invalidUrl }

        var req = URLRequest(url: url)
        req.httpMethod = method
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        if let bearerToken, !bearerToken.isEmpty {
            req.setValue("Bearer \(bearerToken)", forHTTPHeaderField: "Authorization")
        }
        if let body {
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
            req.httpBody = try encoder.encode(AnyEncodable(body))
        }

        let (data, response) = try await session.data(for: req)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0

        if let envelope = try? decoder.decode(ApiEnvelope<ResponseData>.self, from: data) {
            return (status, envelope)
        }
        if status >= 400 {
            throw JssApiError.httpError(statusCode: status, message: "Request failed (HTTP \(status)).")
        }
        throw JssApiError.decodingFailed
    }

    func downloadRawBytes(from signedUrl: String, bearerToken: String?) async throws -> Data {
        guard let url = URL(string: signedUrl) else { throw JssApiError.invalidUrl }
        var req = URLRequest(url: url)
        req.httpMethod = "GET"
        if let bearerToken, !bearerToken.isEmpty {
            req.setValue("Bearer \(bearerToken)", forHTTPHeaderField: "Authorization")
        }
        let (data, response) = try await session.data(for: req)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard (200..<300).contains(status) else {
            throw JssApiError.httpError(statusCode: status, message: "Protected download failed (\(status)).")
        }
        return data
    }
}

private struct AnyEncodable: Encodable {
    private let encodeImpl: (Encoder) throws -> Void

    init(_ wrapped: Encodable) {
        self.encodeImpl = wrapped.encode
    }

    func encode(to encoder: Encoder) throws {
        try encodeImpl(encoder)
    }
}
