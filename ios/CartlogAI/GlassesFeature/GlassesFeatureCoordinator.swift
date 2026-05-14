import Foundation
import Combine

@MainActor
public class GlassesFeatureCoordinator: ObservableObject {
    @Published public var pairingManager = GlassesPairingManager()
    private var photoCapture = GlassesPhotoCapture()
    private var audioStream = GlassesAudioStream()
    private var wakeWordDetector: WakeWordDetector?
    
    private var cancellables = Set<AnyCancellable>()
    private var uploadTask: Task<Void, Never>?
    
    // In a real app this would be injected via NetworkManager
    // For now we just mock an upload action
    public var onImageCaptured: ((Data) -> Void)?
    
    public init() {
        setupBindings()
        
        do {
            // Replace with real access key
            self.wakeWordDetector = try PorcupineWakeWordDetector(accessKey: "MOCK_KEY")
        } catch {
            print("Failed to init real WakeWordDetector, falling back to mock: \(error)")
            self.wakeWordDetector = MockWakeWordDetector()
        }
    }
    
    private func setupBindings() {
        pairingManager.$state
            .receive(on: DispatchQueue.main)
            .sink { [weak self] state in
                self?.handleStateChange(state)
            }
            .store(in: &cancellables)
    }
    
    private func handleStateChange(_ state: GlassesState) {
        print("Glasses state changed to: \(state)")
        switch state {
        case .connected:
            print("Starting listening flow...")
            startListening()
        case .disconnected, .paused, .error:
            print("Stopping listening flow...")
            stopListening()
        case .connecting:
            break
        }
    }
    
    private func startListening() {
        do {
            print("Starting audio stream...")
            try audioStream.start()
            print("Audio stream started. Starting WakeWordDetector...")
            
            Task {
                await wakeWordDetector?.start(audioFrames: audioStream.audioFrames)
                
                guard let detections = wakeWordDetector?.detections else { return }
                for await detection in detections {
                    print("Received detection event: \(detection.keyword)")
                    if detection.keyword == "hey_cart" || detection.keyword == "porcupine" {
                        handleWakeWordDetection()
                    }
                }
            }
        } catch {
            print("Failed to start audio stream: \(error)")
        }
    }
    
    private func stopListening() {
        audioStream.stop()
        wakeWordDetector?.stop()
    }
    
    private func handleWakeWordDetection() {
        print("Wake word detected! Triggering capture...")
        
        Task {
            do {
                let imageData = try await photoCapture.capture()
                print("Photo captured successfully, \(imageData.count) bytes.")
                self.onImageCaptured?(imageData)
            } catch {
                print("Failed to capture photo: \(error)")
            }
        }
    }
}
