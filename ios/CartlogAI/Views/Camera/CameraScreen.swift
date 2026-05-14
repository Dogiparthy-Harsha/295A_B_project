import SwiftUI

struct CameraScreen: View {
    @StateObject private var cameraManager = CameraManager()
    @StateObject private var viewModel = CameraViewModel()
    @StateObject private var speechManager = SpeechRecognizerManager()
    @EnvironmentObject var glassesCoordinator: GlassesFeatureCoordinator
    @State private var showGlassesSettings = false
    
    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            
            if cameraManager.permissionGranted {
                CameraPreviewView(cameraManager: cameraManager)
                    .ignoresSafeArea()
            }
            
            // Top UI (Glasses Settings Button)
            VStack {
                HStack {
                    Button(action: { showGlassesSettings = true }) {
                        Image(systemName: glassesCoordinator.pairingManager.state == .disconnected ? "sunglasses" : "sunglasses.fill")
                            .font(.system(size: 20))
                            .foregroundColor(glassesCoordinator.pairingManager.state == .disconnected ? .white : .blue)
                            .padding()
                            .background(Color.black.opacity(0.5))
                            .clipShape(Circle())
                    }
                    .padding(.leading, 20)
                    .padding(.top, 50)
                    Spacer()
                }
                Spacer()
            }
            
            // Chat Bubbles
            if !viewModel.chatMessages.isEmpty && viewModel.searchResults == nil {
                ScrollViewReader { proxy in
                    ScrollView {
                        LazyVStack(spacing: 8) {
                            ForEach(viewModel.chatMessages) { msg in
                                ChatBubble(message: msg)
                                    .id(msg.id)
                            }
                        }
                        .padding(.horizontal)
                        .padding(.top, 100)
                        .padding(.bottom, 200)
                    }
                    .onChange(of: viewModel.chatMessages.count) { _ in
                        if let last = viewModel.chatMessages.last {
                            withAnimation { proxy.scrollTo(last.id, anchor: .bottom) }
                        }
                    }
                }
            }
            
            // Search Results
            if let results = viewModel.searchResults {
                ScrollView {
                    LazyVStack(spacing: 10) {
                        if let ebay = results.ebay {
                            ForEach(ebay) { item in ProductCard(item: item, source: "eBay") }
                        }
                        if let amazon = results.amazon {
                            ForEach(amazon) { item in ProductCard(item: item, source: "Amazon") }
                        }
                    }
                    .padding(.horizontal)
                    .padding(.top, 100)
                    .padding(.bottom, 200)
                }
            }
            
            // Bottom UI
            VStack {
                Spacer()
                
                // Text Input
                HStack {
                    TextField("Ask about a product...", text: $viewModel.currentMessage)
                        .padding()
                        .background(Color.black.opacity(0.6))
                        .cornerRadius(24)
                        .foregroundColor(.white)
                        .onChange(of: speechManager.transcribedText) { newText in
                            if !newText.isEmpty {
                                viewModel.currentMessage = newText
                            }
                        }
                    
                    Button(action: {
                        speechManager.startTranscribing()
                    }) {
                        Image(systemName: speechManager.isListening ? "mic.fill" : "mic")
                            .foregroundColor(speechManager.isListening ? .red : .white)
                            .padding()
                            .background(Color.white.opacity(0.1))
                            .clipShape(Circle())
                    }
                    
                    Button(action: {
                        viewModel.sendTextMessage()
                    }) {
                        Image(systemName: "paperplane.fill")
                            .foregroundColor(.white)
                            .padding()
                            .background(Color.blue)
                            .clipShape(Circle())
                    }
                }
                .padding(.horizontal)
                
                // Capture & Reset
                HStack {
                    if !viewModel.chatMessages.isEmpty {
                        Button(action: { viewModel.clearResults() }) {
                            Image(systemName: "arrow.clockwise")
                                .foregroundColor(.white)
                                .padding()
                                .background(Color.white.opacity(0.2))
                                .clipShape(Circle())
                        }
                        Spacer()
                    }
                    
                    Button(action: {
                        cameraManager.capturePhoto()
                    }) {
                        ZStack {
                            Circle().fill(Color.white.opacity(0.2)).frame(width: 80, height: 80)
                            Circle().stroke(Color.white, lineWidth: 3).frame(width: 70, height: 70)
                        }
                    }
                    
                    if !viewModel.chatMessages.isEmpty { Spacer().frame(width: 50) }
                }
                .frame(maxWidth: .infinity)
                .padding(.bottom, 30)
                .padding(.top, 10)
            }
            
            if viewModel.isProcessing {
                ZStack {
                    Color.black.opacity(0.5).ignoresSafeArea()
                    ProgressView("Analyzing...")
                        .foregroundColor(.white)
                        .progressViewStyle(CircularProgressViewStyle(tint: .white))
                }
            }
            
            // Glasses active indicator
            if case .connected = glassesCoordinator.pairingManager.state {
                VStack {
                    HStack {
                        Spacer()
                        Label("Glasses Active", systemImage: "sunglasses.fill")
                            .font(.caption)
                            .padding(8)
                            .background(Color.blue.opacity(0.8))
                            .foregroundColor(.white)
                            .cornerRadius(10)
                            .padding()
                    }
                    Spacer()
                }
                .allowsHitTesting(false)
            }
        }
        .onChange(of: cameraManager.capturedImage) { newImage in
            if let image = newImage {
                viewModel.sendImageMessage(image: image)
                cameraManager.capturedImage = nil
            }
        }
        .onAppear {
            glassesCoordinator.onImageCaptured = { imageData in
                if let image = UIImage(data: imageData) {
                    viewModel.sendImageMessage(image: image)
                }
            }
        }
        .sheet(isPresented: $showGlassesSettings) {
            NavigationView {
                GlassesSettingsView()
            }
        }
    }
}
