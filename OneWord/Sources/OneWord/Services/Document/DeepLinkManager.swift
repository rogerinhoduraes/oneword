//
//  DeepLinkManager.swift
//  OneWord
//
//  Created for OneWord - RSVP Reader iOS/macOS
//

import Foundation
import SwiftData
import SwiftUI

/// Gerenciador de Deep Links (URL Schemes `oneword://`) para integração com a Extensão do Chrome e outros navegadores.
///
/// Esquemas suportados:
/// - `oneword://read?text=<texto>&title=<titulo>&url=<url_origem>`: Abre e inicia a leitura imediata do texto fornecido.
/// - `oneword://open?url=<url_web>`: Baixa e extrai o artigo da web fornecido via `WebArticleExtractor` e inicia a leitura.
@MainActor
public final class DeepLinkManager: Sendable {
    public static let shared = DeepLinkManager()
    
    private init() {}
    
    /// Analisa e processa um URL de deep link recebido pelo aplicativo.
    /// - Parameters:
    ///   - url: URL com esquema `oneword://`
    ///   - context: Contexto do SwiftData para persistência do documento importado.
    /// - Returns: O `Document` criado e pronto para leitura, ou `nil` caso não seja uma requisição de leitura direta.
    /// URL externa que `handle` baixaria (`open`/`import` com `url=`); `nil` para os demais links.
    /// Qualquer site pode disparar `oneword://`, então esse download só começa depois de o usuário confirmar.
    public func webImportTarget(in url: URL) -> URL? {
        guard url.scheme?.lowercased() == "oneword",
              let components = URLComponents(url: url, resolvingAgainstBaseURL: false) else {
            return nil
        }
        let action = (components.host ?? components.path).trimmingCharacters(in: CharacterSet(charactersIn: "/")).lowercased()
        guard action == "open" || action == "import",
              let value = components.queryItems?.first(where: { $0.name.lowercased() == "url" })?.value else {
            return nil
        }
        return URL(string: value)
    }
    
    public func handle(url: URL, context: ModelContext) async throws -> Document? {
        guard let scheme = url.scheme?.lowercased(), scheme == "oneword" else {
            return nil
        }
        
        guard let components = URLComponents(url: url, resolvingAgainstBaseURL: false) else {
            return nil
        }
        
        let action = (components.host ?? components.path).trimmingCharacters(in: CharacterSet(charactersIn: "/")).lowercased()
        let queryItems = components.queryItems ?? []
        
        func param(_ name: String) -> String? {
            queryItems.first(where: { $0.name.lowercased() == name.lowercased() })?.value
        }
        
        switch action {
        case "read":
            guard let rawText = param("text"), !rawText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                return nil
            }
            
            let title = param("title")?.trimmingCharacters(in: .whitespacesAndNewlines)
            let finalTitle = (title?.isEmpty == false) ? title! : String(localized: "Artigo do Chrome")
            
            let parser = TextParser()
            let (cleanedText, words) = parser.parse(rawText: rawText)
            
            let document = Document(
                title: finalTitle,
                rawText: cleanedText,
                words: words
            )
            
            context.insert(document)
            try? context.save()
            return document
            
        case "open", "import":
            if let targetURLString = param("url"), let targetURL = URL(string: targetURLString) {
                let extractor = WebArticleExtractor()
                let extracted = try await extractor.extract(from: targetURL)
                
                let document = Document(
                    title: extracted.title,
                    rawText: extracted.textContent,
                    words: extracted.words
                )
                
                context.insert(document)
                try? context.save()
                return document
            } else if let rawText = param("text"), !rawText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                let title = param("title") ?? String(localized: "Artigo Web")
                let parser = TextParser()
                let (cleanedText, words) = parser.parse(rawText: rawText)
                
                let document = Document(
                    title: title,
                    rawText: cleanedText,
                    words: words
                )
                
                context.insert(document)
                try? context.save()
                return document
            }
            return nil
            
        default:
            return nil
        }
    }
}

// MARK: - SwiftUI

public extension View {
    /// Trata links `oneword://` e pede confirmação antes de baixar um artigo da web.
    func handlesOneWordDeepLinks(context: ModelContext, onDocument: @escaping @MainActor (Document) -> Void) -> some View {
        modifier(DeepLinkHandlingModifier(context: context, onDocument: onDocument))
    }
}

private struct DeepLinkHandlingModifier: ViewModifier {
    let context: ModelContext
    let onDocument: @MainActor (Document) -> Void
    
    /// Link `oneword://open?url=` aguardando a confirmação do usuário.
    @State private var pendingURL: URL?
    
    func body(content: Content) -> some View {
        content
            .onOpenURL { url in
                if DeepLinkManager.shared.webImportTarget(in: url) != nil {
                    pendingURL = url
                } else {
                    process(url)
                }
            }
            .alert(
                "Importar artigo da web?",
                isPresented: Binding(get: { pendingURL != nil }, set: { if !$0 { pendingURL = nil } }),
                presenting: pendingURL
            ) { url in
                Button("Importar") { process(url) }
                Button("Cancelar", role: .cancel) {}
            } message: { url in
                Text("O OneWord vai baixar o conteúdo de \(Self.host(of: url)) e adicioná-lo à sua biblioteca.")
            }
    }
    
    private static func host(of url: URL) -> String {
        DeepLinkManager.shared.webImportTarget(in: url)?.host ?? ""
    }
    
    private func process(_ url: URL) {
        Task { @MainActor in
            do {
                if let document = try await DeepLinkManager.shared.handle(url: url, context: context) {
                    onDocument(document)
                }
            } catch {
                print("[OneWord DeepLink] Erro ao processar link: \(error.localizedDescription)")
            }
        }
    }
}
