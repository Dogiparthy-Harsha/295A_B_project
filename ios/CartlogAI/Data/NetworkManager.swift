import Foundation

class NetworkManager {
    static let shared = NetworkManager()
    let baseURL = "http://192.168.1.233:8000" // Connecting to Mac's Wi-Fi IP address for physical device testing
    
    func request(endpoint: String, method: String = "GET", body: [String: Any]? = nil, requiresAuth: Bool = true, contentType: String = "application/json") async throws -> Data {
        guard let url = URL(string: baseURL + endpoint) else { throw URLError(.badURL) }
        
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue(contentType, forHTTPHeaderField: "Content-Type")
        
        if requiresAuth {
            if let token = TokenManager.shared.getToken() {
                request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
            } else {
                throw URLError(.userAuthenticationRequired)
            }
        }
        
        if let body = body {
            if contentType == "application/x-www-form-urlencoded" {
                var components = URLComponents()
                components.queryItems = body.map { URLQueryItem(name: $0.key, value: "\($0.value)") }
                request.httpBody = components.query?.data(using: .utf8)
            } else {
                request.httpBody = try? JSONSerialization.data(withJSONObject: body)
            }
        }
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw URLError(.badServerResponse)
        }
        
        if !(200...299).contains(httpResponse.statusCode) {
            if httpResponse.statusCode == 401 {
                TokenManager.shared.deleteToken()
            }
            throw URLError(.badServerResponse)
        }
        
        return data
    }
}
