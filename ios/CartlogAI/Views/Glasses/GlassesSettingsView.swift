import SwiftUI

struct GlassesSettingsView: View {
    @EnvironmentObject var coordinator: GlassesFeatureCoordinator
    @State private var showingConsent = false
    
    var body: some View {
        Form {
            Section(header: Text("Device Status")) {
                HStack {
                    Text("Status")
                    Spacer()
                    Text(statusText)
                        .foregroundColor(statusColor)
                }
                
                if case let .connected(deviceName, batteryLevel) = coordinator.pairingManager.state {
                    HStack {
                        Text("Device")
                        Spacer()
                        Text(deviceName)
                            .foregroundColor(.secondary)
                    }
                    HStack {
                        Text("Battery")
                        Spacer()
                        Text("\(batteryLevel)%")
                            .foregroundColor(batteryLevel > 20 ? .green : .red)
                    }
                }
            }
            
            Section(header: Text("Management"), footer: Text("Meta AI Smart Glasses integration requires bluetooth and microphone permissions to listen for 'Hey Cart'.")) {
                if coordinator.pairingManager.state == .disconnected {
                    Button(action: {
                        showingConsent = true
                    }) {
                        Text("Pair New Glasses")
                            .foregroundColor(.blue)
                    }
                } else {
                    Button(action: {
                        coordinator.pairingManager.disconnect()
                    }) {
                        Text("Disconnect Glasses")
                            .foregroundColor(.red)
                    }
                }
            }
        }
        .navigationTitle("Meta Glasses")
        .sheet(isPresented: $showingConsent) {
            GlassesConsentView(isPresented: $showingConsent)
        }
    }
    
    private var statusText: String {
        switch coordinator.pairingManager.state {
        case .disconnected: return "Disconnected"
        case .connecting: return "Connecting..."
        case .connected: return "Connected"
        case .paused: return "Paused"
        case .error(let msg): return "Error: \(msg)"
        }
    }
    
    private var statusColor: Color {
        switch coordinator.pairingManager.state {
        case .disconnected: return .secondary
        case .connecting: return .orange
        case .connected: return .green
        case .paused: return .yellow
        case .error: return .red
        }
    }
}

struct GlassesConsentView: View {
    @Binding var isPresented: Bool
    @EnvironmentObject var coordinator: GlassesFeatureCoordinator
    
    var body: some View {
        NavigationView {
            VStack(spacing: 20) {
                Image(systemName: "sunglasses.fill")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 80, height: 80)
                    .foregroundColor(.blue)
                    .padding(.top, 40)
                
                Text("Enable Glasses Mode")
                    .font(.title)
                    .bold()
                
                Text("When Glasses Mode is on, audio from your glasses is processed on your phone to detect the wake word 'Hey Cart'. Audio is not transmitted to our servers. When the wake word is detected, a single photo is captured and uploaded to our servers in the same way as in-app captures.")
                    .font(.body)
                    .multilineTextAlignment(.center)
                    .padding()
                
                Spacer()
                
                Button(action: {
                    // Grant consent and start pairing
                    isPresented = false
                    coordinator.pairingManager.startDiscovery()
                }) {
                    Text("I Agree & Continue")
                        .font(.headline)
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity)
                        .padding()
                        .background(Color.blue)
                        .cornerRadius(10)
                }
                .padding(.horizontal)
                
                Button(action: {
                    isPresented = false
                }) {
                    Text("Cancel")
                        .foregroundColor(.secondary)
                }
                .padding(.bottom, 30)
            }
            .navigationBarHidden(true)
        }
    }
}
