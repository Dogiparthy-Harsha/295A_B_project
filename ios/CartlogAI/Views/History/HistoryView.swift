import SwiftUI

struct HistoryView: View {
    @StateObject private var viewModel = HistoryViewModel()
    
    var body: some View {
        NavigationView {
            Group {
                if viewModel.isLoading && viewModel.conversations.isEmpty {
                    ProgressView("Loading past searches...")
                } else if viewModel.conversations.isEmpty {
                    Text("No past searches found.")
                        .foregroundColor(.gray)
                } else {
                    List {
                        ForEach(viewModel.conversations) { convo in
                            VStack(alignment: .leading, spacing: 4) {
                                Text(convo.title)
                                    .font(.headline)
                                Text(formatDate(convo.created_at))
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                            .padding(.vertical, 4)
                        }
                        .onDelete(perform: deleteConversations)
                    }
                }
            }
            .navigationTitle("Past Searches")
            .onAppear {
                Task {
                    await viewModel.fetchHistory()
                }
            }
        }
    }
    
    private func deleteConversations(at offsets: IndexSet) {
        for index in offsets {
            let convo = viewModel.conversations[index]
            Task {
                await viewModel.deleteConversation(id: convo.id)
            }
        }
    }
    
    private func formatDate(_ dateString: String) -> String {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = formatter.date(from: dateString) {
            let displayFormatter = DateFormatter()
            displayFormatter.dateStyle = .medium
            displayFormatter.timeStyle = .short
            return displayFormatter.string(from: date)
        }
        return dateString
    }
}
