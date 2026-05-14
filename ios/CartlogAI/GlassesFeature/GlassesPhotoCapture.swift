import Foundation
import UIKit

public class GlassesPhotoCapture {
    public init() {}
    
    /// Triggers a one-shot photo via MWDAT camera API (mocked here).
    /// Returns image bytes.
    public func capture() async throws -> Data {
        // Mock capture latency: 200–400 ms as per the spec
        let latency = UInt64.random(in: 200_000_000...400_000_000)
        try await Task.sleep(nanoseconds: latency)
        
        // Mock returning a blank dummy image
        let rect = CGRect(x: 0, y: 0, width: 640, height: 480)
        UIGraphicsBeginImageContext(rect.size)
        let context = UIGraphicsGetCurrentContext()
        context?.setFillColor(UIColor.darkGray.cgColor)
        context?.fill(rect)
        let image = UIGraphicsGetImageFromCurrentImageContext()
        UIGraphicsEndImageContext()
        
        guard let data = image?.jpegData(compressionQuality: 0.8) else {
            throw NSError(domain: "GlassesPhotoCapture", code: 1, userInfo: [NSLocalizedDescriptionKey: "Failed to capture mock photo."])
        }
        return data
    }
}
