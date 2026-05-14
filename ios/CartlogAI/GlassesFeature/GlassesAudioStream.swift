import Foundation
import AVFoundation

public class GlassesAudioStream: NSObject, ObservableObject {
    private let audioEngine = AVAudioEngine()
    private var inputNode: AVAudioInputNode { audioEngine.inputNode }
    
    // An AsyncStream to deliver audio frames (16-bit PCM, typically)
    private var continuation: AsyncStream<[Int16]>.Continuation?
    public var audioFrames: AsyncStream<[Int16]> {
        AsyncStream { continuation in
            self.continuation = continuation
        }
    }
    
    public override init() {
        super.init()
    }
    
    public func start() throws {
        let audioSession = AVAudioSession.sharedInstance()
        // .playAndRecord to allow microphone and speaker, .allowBluetooth to allow Meta Glasses
        try audioSession.setCategory(.playAndRecord, mode: .voiceChat, options: [.allowBluetooth, .allowBluetoothA2DP, .defaultToSpeaker])
        try audioSession.setActive(true)
        
        let format = inputNode.inputFormat(forBus: 0)
        
        inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak self] (buffer, time) in
            self?.process(buffer: buffer)
        }
        
        audioEngine.prepare()
        try audioEngine.start()
    }
    
    public func stop() {
        audioEngine.stop()
        inputNode.removeTap(onBus: 0)
        continuation?.finish()
        continuation = nil
    }
    
    private func process(buffer: AVAudioPCMBuffer) {
        guard let channelData = buffer.int16ChannelData else { return }
        let channelDataValue = channelData.pointee
        let frameLength = Int(buffer.frameLength)
        let frames = Array(UnsafeBufferPointer(start: channelDataValue, count: frameLength))
        continuation?.yield(frames)
    }
}
