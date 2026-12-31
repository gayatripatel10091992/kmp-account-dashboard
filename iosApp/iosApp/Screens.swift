import SwiftUI
import Shared

// Q6 + Q11. Totals, shares, search, validation and money text all arrive ready from Kotlin. These views only draw.

struct OverviewView: View {
    let dashboard: Dashboard
    let summary: Summary?

    var body: some View {
        List {
            if let summary {
                Section {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Total balance").font(.subheadline).foregroundColor(.secondary)
                        Text(summary.total.formatted()).font(.system(size: 36, weight: .semibold))
                        HStack {
                            Text("In \(summary.income.formatted())")
                            Spacer()
                            Text("Out \(summary.spent.formatted())")
                        }.font(.subheadline)
                    }.padding(.vertical, 6)
                }
            }
            Section("Accounts") {
                ForEach(dashboard.accounts, id: \.id) { account in
                    AmountRow(title: account.name, subtitle: "\(account.type.label) ending \(account.lastFour)", amount: account.balance)
                }
            }
            if let summary, !summary.byCategory.isEmpty {
                Section("Spending this month") {
                    ForEach(summary.byCategory.prefix(4), id: \.category) { item in
                        VStack(spacing: 6) {
                            HStack {
                                Text(item.category)
                                Spacer()
                                Text(item.spent.formatted()).fontWeight(.medium)
                            }
                            ProgressView(value: item.share)
                        }.padding(.vertical, 4)
                    }
                }
            }
        }
    }
}

struct ActivityView: View {
    let state: DashboardUiState
    let onSearch: (String) -> Void
    @State private var query = ""

    var body: some View {
        List {
            if state.visibleTransactions.isEmpty { Text("No transactions match \"\(query)\"") }
            ForEach(state.visibleTransactions, id: \.id) { item in
                AmountRow(title: item.merchant, subtitle: "\(item.category) · \(item.date)", amount: item.amount, highlightIncome: true)
            }
        }
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search merchant or category")
        .onChange(of: query) { onSearch($0) } // the filtering itself is shared Kotlin
    }
}

struct ProfileView: View {
    let state: DashboardUiState
    let store: DashboardStore
    let locateOnStart: Bool
    @State private var name: String
    @State private var email: String
    private let device = SharedApp.shared.device() // Q13. expect/actual: UIDevice answers on iOS

    init(state: DashboardUiState, profile: Profile, store: DashboardStore, locateOnStart: Bool) {
        self.state = state
        self.store = store
        self.locateOnStart = locateOnStart
        _name = State(initialValue: profile.name)
        _email = State(initialValue: profile.email)
    }

    var body: some View {
        Form {
            Section("Your details") {
                TextField("Full name", text: $name)
                // Q12. The message comes from the shared ValidateProfile, so Android shows exactly the same words.
                if let error = state.profileErrors.name { Text(error).font(.footnote).foregroundColor(.red) }
                TextField("Email", text: $email).keyboardType(.emailAddress).textInputAutocapitalization(.never)
                if let error = state.profileErrors.email { Text(error).font(.footnote).foregroundColor(.red) }
                Button(state.profileSaved ? "Saved" : "Save changes") { store.saveProfile(name: name, email: email) }
                if let error = state.profileSaveError { Text(error.userMessage).font(.footnote).foregroundColor(.red) }
            }
            Section("This device") {
                Text(device.model)
                Text(device.system).foregroundColor(.secondary)
            }
            Section("Approximate location") {
                Text(state.locationText)
                // Q15. One shared call. Kotlin asks CoreLocation, and iOS shows its own permission question.
                Button(state.isLocating ? "Finding you..." : "Use my location") { store.locate() }.disabled(state.isLocating)
            }
        }
        .onAppear { if locateOnStart { store.locate() } }
    }
}

private struct AmountRow: View {
    let title: String
    let subtitle: String
    let amount: Money
    var highlightIncome = false

    var body: some View {
        let income = highlightIncome && amount.cents > 0
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).fontWeight(.medium)
                Text(subtitle).font(.footnote).foregroundColor(.secondary)
            }
            Spacer()
            Text((income ? "+" : "") + amount.formatted()).fontWeight(.semibold).foregroundColor(income ? .brand : .primary)
        }
    }
}
