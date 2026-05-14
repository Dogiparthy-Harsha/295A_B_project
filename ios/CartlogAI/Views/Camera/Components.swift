import SwiftUI

struct ChatBubble: View {
    let message: ChatMessageUi
    
    var body: some View {
        HStack {
            if message.role == "user" { Spacer() }
            
            Text(message.content)
                .padding()
                .background(message.role == "user" ? Color.blue : Color.gray.opacity(0.3))
                .foregroundColor(.white)
                .cornerRadius(16)
                .frame(maxWidth: 250, alignment: message.role == "user" ? .trailing : .leading)
            
            if message.role == "assistant" { Spacer() }
        }
    }
}

struct ProductCard: View {
    let item: ProductItem
    let source: String
    @Environment(\.openURL) var openURL
    
    var body: some View {
        Button(action: {
            if let urlStr = item.url, let url = URL(string: urlStr) {
                openURL(url)
            }
        }) {
            HStack(spacing: 12) {
                if let imageUrl = item.image_url, let url = URL(string: imageUrl) {
                    AsyncImage(url: url) { image in
                        image.resizable().aspectRatio(contentMode: .fill)
                    } placeholder: {
                        Color.white.opacity(0.1)
                    }
                    .frame(width: 80, height: 80)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                }
                
                VStack(alignment: .leading, spacing: 4) {
                    Text(item.title ?? "Unknown")
                        .foregroundColor(.white)
                        .font(.subheadline)
                        .fontWeight(.semibold)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)
                    
                    HStack {
                        Text(item.price ?? "N/A")
                            .foregroundColor(.green)
                            .fontWeight(.bold)
                        Spacer()
                        Text(source)
                            .font(.caption)
                            .foregroundColor(source == "Amazon" ? .orange : .blue)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background((source == "Amazon" ? Color.orange : Color.blue).opacity(0.2))
                            .cornerRadius(4)
                    }
                }
            }
            .padding()
            .background(Color.black.opacity(0.7))
            .cornerRadius(16)
            .overlay(
                RoundedRectangle(cornerRadius: 16)
                    .stroke(Color.white.opacity(0.1), lineWidth: 1)
            )
        }
        .buttonStyle(PlainButtonStyle())
    }
}
