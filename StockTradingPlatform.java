import java.io.*;
import java.util.*;
import java.text.SimpleDateFormat;

// --- DOMAIN MODELS ---

class Stock {
    private String symbol;
    private String name;
    private double currentPrice;

    public Stock(String symbol, String name, double initialPrice) {
        this.symbol = symbol;
        this.name = name;
        this.currentPrice = initialPrice;
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public double getCurrentPrice() { return currentPrice; }

    // Simulates market volatility (-5% to +5% fluctuation)
    public void fluctuatePrice() {
        Random rand = new Random();
        double changePercent = (rand.nextDouble() * 0.10) - 0.05; 
        this.currentPrice += this.currentPrice * changePercent;
        if (this.currentPrice < 1.0) this.currentPrice = 1.0; // Prevent negative/zero prices
    }
}

class Transaction {
    private String type;
    private String symbol;
    private int quantity;
    private double price;
    private String timestamp;

    public Transaction(String type, String symbol, int quantity, double price) {
        this.type = type;
        this.symbol = symbol;
        this.quantity = quantity;
        this.price = price;
        this.timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    @Override
    public String toString() {
        return String.format("[%s] %-4s | %-6s | Qty: %-4d | Price: $%.2f", timestamp, type, symbol, quantity, price);
    }
}

// --- CORE SYSTEM ---

class Market {
    private Map<String, Stock> stocks = new HashMap<>();

    public Market() {
        // Initialize with realistic tech stocks
        stocks.put("AAPL", new Stock("AAPL", "Apple Inc.", 175.50));
        stocks.put("GOOGL", new Stock("GOOGL", "Alphabet Inc.", 140.20));
        stocks.put("MSFT", new Stock("MSFT", "Microsoft Corp.", 330.10));
        stocks.put("TSLA", new Stock("TSLA", "Tesla Inc.", 210.80));
        stocks.put("AMZN", new Stock("AMZN", "Amazon.com", 130.40));
    }

    public void updateMarket() {
        for (Stock stock : stocks.values()) {
            stock.fluctuatePrice();
        }
    }

    public void displayMarket() {
        System.out.println("\n==============================================");
        System.out.println("             LIVE MARKET DATA                 ");
        System.out.println("==============================================");
        System.out.printf("%-8s | %-20s | %-10s%n", "SYMBOL", "COMPANY NAME", "PRICE");
        System.out.println("----------------------------------------------");
        for (Stock stock : stocks.values()) {
            System.out.printf("%-8s | %-20s | $%-9.2f%n", stock.getSymbol(), stock.getName(), stock.getCurrentPrice());
        }
        System.out.println("==============================================");
    }

    public Stock getStock(String symbol) {
        return stocks.get(symbol.toUpperCase());
    }
}

class Portfolio {
    private double cashBalance;
    private Map<String, Integer> holdings = new HashMap<>();
    private List<Transaction> history = new ArrayList<>();
    private final String DATA_FILE = "trading_data.txt";

    public Portfolio(double initialCash) {
        this.cashBalance = initialCash;
        loadPortfolio();
    }

    public void buyStock(Market market, String symbol, int quantity) {
        Stock stock = market.getStock(symbol);
        if (stock == null) {
            System.out.println("Error: Invalid stock symbol.");
            return;
        }
        double totalCost = stock.getCurrentPrice() * quantity;
        if (cashBalance >= totalCost) {
            cashBalance -= totalCost;
            holdings.put(stock.getSymbol(), holdings.getOrDefault(stock.getSymbol(), 0) + quantity);
            history.add(new Transaction("BUY", stock.getSymbol(), quantity, stock.getCurrentPrice()));
            System.out.printf("Success: Bought %d shares of %s for $%.2f%n", quantity, stock.getSymbol(), totalCost);
            savePortfolio();
        } else {
            System.out.println("Error: Insufficient funds.");
        }
    }

    public void sellStock(Market market, String symbol, int quantity) {
        Stock stock = market.getStock(symbol);
        if (stock == null) {
            System.out.println("Error: Invalid stock symbol.");
            return;
        }
        int currentShares = holdings.getOrDefault(stock.getSymbol(), 0);
        if (currentShares >= quantity) {
            double totalRevenue = stock.getCurrentPrice() * quantity;
            cashBalance += totalRevenue;
            
            if (currentShares == quantity) {
                holdings.remove(stock.getSymbol());
            } else {
                holdings.put(stock.getSymbol(), currentShares - quantity);
            }
            
            history.add(new Transaction("SELL", stock.getSymbol(), quantity, stock.getCurrentPrice()));
            System.out.printf("Success: Sold %d shares of %s for $%.2f%n", quantity, stock.getSymbol(), totalRevenue);
            savePortfolio();
        } else {
            System.out.println("Error: You don't own enough shares to sell.");
        }
    }

    public void displayPortfolio(Market market) {
        System.out.println("\n==============================================");
        System.out.println("               YOUR PORTFOLIO                 ");
        System.out.println("==============================================");
        System.out.printf("Available Cash: $%.2f%n", cashBalance);
        System.out.println("----------------------------------------------");
        System.out.printf("%-8s | %-8s | %-10s | %-10s%n", "SYMBOL", "SHARES", "CURR PRICE", "TOTAL VAL");
        System.out.println("----------------------------------------------");
        
        double totalStockValue = 0;
        if (holdings.isEmpty()) {
            System.out.println("No stocks currently held.");
        } else {
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                Stock stock = market.getStock(entry.getKey());
                double currentValue = stock.getCurrentPrice() * entry.getValue();
                totalStockValue += currentValue;
                System.out.printf("%-8s | %-8d | $%-9.2f | $%-9.2f%n", entry.getKey(), entry.getValue(), stock.getCurrentPrice(), currentValue);
            }
        }
        System.out.println("----------------------------------------------");
        System.out.printf("TOTAL NET WORTH (Cash + Stocks): $%.2f%n", (cashBalance + totalStockValue));
        System.out.println("==============================================");
    }

    public void displayHistory() {
        System.out.println("\n--- Transaction Ledger ---");
        if (history.isEmpty()) {
            System.out.println("No transactions yet.");
        } else {
            for (Transaction t : history) {
                System.out.println(t.toString());
            }
        }
    }

    // File I/O: Save state
    private void savePortfolio() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(DATA_FILE))) {
            writer.println(cashBalance);
            for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
                writer.println(entry.getKey() + "," + entry.getValue());
            }
        } catch (IOException e) {
            System.out.println("Warning: Could not save portfolio data.");
        }
    }

    // File I/O: Load state
    private void loadPortfolio() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;

        try (Scanner fileScanner = new Scanner(file)) {
            if (fileScanner.hasNextDouble()) {
                this.cashBalance = Double.parseDouble(fileScanner.nextLine());
            }
            while (fileScanner.hasNextLine()) {
                String[] data = fileScanner.nextLine().split(",");
                if (data.length == 2) {
                    holdings.put(data[0], Integer.parseInt(data[1]));
                }
            }
        } catch (Exception e) {
            System.out.println("Warning: Could not load previous portfolio data. Starting fresh.");
        }
    }
}

// --- MAIN APPLICATION ENTRY ---

public class StockTradingPlatform {
    private static Scanner scanner = new Scanner(System.in);
    private static Market market = new Market();
    private static Portfolio portfolio = new Portfolio(10000.00); // $10,000 starting cash

    public static void main(String[] args) {
        boolean running = true;

        System.out.println("=========================================");
        System.out.println("     Terminal Stock Exchange (TSX)       ");
        System.out.println("=========================================");

        while (running) {
            market.updateMarket(); // Simulate time passing and prices changing

            System.out.println("\n--- Main Menu ---");
            System.out.println("1. View Live Market");
            System.out.println("2. View My Portfolio");
            System.out.println("3. Buy Stock");
            System.out.println("4. Sell Stock");
            System.out.println("5. View Transaction History");
            System.out.println("6. Exit Platform");
            System.out.print("Select an operation (1-6): ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    market.displayMarket();
                    break;
                case "2":
                    portfolio.displayPortfolio(market);
                    break;
                case "3":
                    handleTrade("BUY");
                    break;
                case "4":
                    handleTrade("SELL");
                    break;
                case "5":
                    portfolio.displayHistory();
                    break;
                case "6":
                    running = false;
                    System.out.println("Saving data... Exiting platform. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
        scanner.close();
    }

    private static void handleTrade(String type) {
        market.displayMarket();
        System.out.print("Enter Stock Symbol to " + type + ": ");
        String symbol = scanner.nextLine().toUpperCase();
        
        System.out.print("Enter quantity: ");
        try {
            int quantity = Integer.parseInt(scanner.nextLine());
            if (quantity <= 0) {
                System.out.println("Quantity must be greater than 0.");
                return;
            }

            if (type.equals("BUY")) {
                portfolio.buyStock(market, symbol, quantity);
            } else {
                portfolio.sellStock(market, symbol, quantity);
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid quantity entered.");
        }
    }
}