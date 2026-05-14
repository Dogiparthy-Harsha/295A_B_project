import Foundation
import Porcupine

public struct WakeWordDetected {
    public let keyword: String
    public let confidence: Float
    public let timestampMs: UInt64
}

public protocol WakeWordDetector {
    func start(audioFrames: AsyncStream<[Int16]>) async
    func stop()
    var detections: AsyncStream<WakeWordDetected> { get }
}

public class PorcupineWakeWordDetector: WakeWordDetector {
    private var porcupineManager: PorcupineManager?
    private var isListening = false
    
    private var detectionContinuation: AsyncStream<WakeWordDetected>.Continuation?
    public var detections: AsyncStream<WakeWordDetected> {
        AsyncStream { continuation in
            self.detectionContinuation = continuation
        }
    }
    
    public init(accessKey: String) throws {
        // Initialize with default wake words for now or a custom "Hey Cart" keyword path
        self.porcupineManager = try PorcupineManager(
            accessKey: accessKey,
            keyword: .porcupine, // Using default keyword for mock. Replace with custom "Hey Cart"
            onDetection: { [weak self] keywordIndex in
                let detection = WakeWordDetected(keyword: "hey_cart", confidence: 1.0, timestampMs: UInt64(Date().timeIntervalSince1970 * 1000))
                self?.detectionContinuation?.yield(detection)
            }
        )
    }
    
    public func start(audioFrames: AsyncStream<[Int16]>) async {
        guard !isListening else { return }
        isListening = true
        
        // In a real integration, we'd feed `audioFrames` to Porcupine directly
        // if using `Porcupine` instead of `PorcupineManager` which manages its own audio.
        // For now, we just start the manager.
        do {
            try porcupineManager?.start()
        } catch {
            print("Failed to start PorcupineManager: \(error)")
        }
    }
    
    public func stop() {
        isListening = false
        do {
            try porcupineManager?.stop()
        } catch {
            print("Failed to stop PorcupineManager: \(error)")
        }
    }
}

public class MockWakeWordDetector: WakeWordDetector {
    private var isListening = false
    private var listeningTask: Task<Void, Never>?
    
    private var detectionContinuation: AsyncStream<WakeWordDetected>.Continuation?
    public var detections: AsyncStream<WakeWordDetected> {
        AsyncStream { continuation in
            self.detectionContinuation = continuation
        }
    }
    
    public init() {}
    
    public func start(audioFrames: AsyncStream<[Int16]>) async {
        guard !isListening else { return }
        isListening = true
        print("MockWakeWordDetector started. Waiting 5 seconds to simulate 'Hey Cart'...")
        
        listeningTask = Task {
            // Simulate waiting 5 seconds before "hearing" the wake word
            try? await Task.sleep(nanoseconds: 5_000_000_000)
            
            if isListening {
                print("MockWakeWordDetector: 🎯 Simulated 'Hey Cart' detected!")
                let detection = WakeWordDetected(keyword: "hey_cart", confidence: 1.0, timestampMs: UInt64(Date().timeIntervalSince1970 * 1000))
                detectionContinuation?.yield(detection)
            }
        }
    }
    
    public func stop() {
        isListening = false
        listeningTask?.cancel()
    }
}
