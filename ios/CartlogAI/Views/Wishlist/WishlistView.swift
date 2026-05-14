import SwiftUI

struct WishlistView: View {
    @StateObject private var viewModel = WishlistViewModel()
    
    var body: some View {
        NavigationView {
            Group {
                if viewModel.isLoading && viewModel.items.isEmpty {
                    ProgressView("Loading wishlist...")
                } else if viewModel.items.isEmpty {
                    Text("Your wishlist is empty.")
                        .foregroundColor(.gray)
                } else {
                    List {
                        ForEach(viewModel.items) { item in
                            WishlistRow(item: item)
                        }
                        .onDelete(perform: deleteItems)
                    }
                }
            }
            .navigationTitle("Favourites")
            .onAppear {
                Task {
                    await viewModel.fetchWishlist()
                }
            }
        }
    }
    
    private func deleteItems(at offsets: IndexSet) {
        for index in offsets {
            let item = viewModel.items[index]
            Task {
                await viewModel.deleteItem(id: item.id)
            }
        }
    }
}

struct WishlistRow: View {
    let item: WishlistItem
    
    var body: some View {
        HStack(spacing: 12) {
            if let imageUrl = item.image_url, let url = URL(string: imageUrl) {
                AsyncImage(url: url) { image in
                    image.resizable()
                         .aspectRatio(contentMode: .fill)
                } placeholder: {
                    Color.gray.opacity(0.3)
                }
                .frame(width: 60, height: 60)
                .cornerRadius(8)
            } else {
                Color.gray.opacity(0.3)
                    .frame(width: 60, height: 60)
                    .cornerRadius(8)
            }
            
            VStack(alignment: .leading, spacing: 4) {
                Text(item.title)
                    .font(.headline)
                    .lineLimit(2)
                
                if let price = item.price {
                    Text(price)
                        .font(.subheadline)
                        .foregroundColor(.green)
                }
                
                Text(item.source)
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding(.vertical, 4)
    }
}
