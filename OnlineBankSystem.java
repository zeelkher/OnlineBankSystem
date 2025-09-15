import java.util.*;
import java.time.LocalDateTime;
import java.util.Scanner;

// ================== Exception ==================
class BankException extends Exception {
    public BankException(String message) {
        super(message);
    }
}

// ================== Console Utility ==================
class Console {
    private static final Scanner sc = new Scanner(System.in);

    public static String readLine(String prompt) {
        System.out.print(prompt);
        String s = sc.nextLine();
        return s == null ? "" : s.trim();
    }

    public static int readInt(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    public static double readDouble(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid amount like 100 or 99.99");
            }
        }
    }

    public static void println(String s) {
        System.out.println(s);
    }

    public static void printlnBanner(String title) {
        System.out.println("====================================================");
        System.out.println("                 " + title);
        System.out.println("====================================================");
    }
}

// ================== Transaction ==================
class Transaction {
    private final LocalDateTime dateTime;
    private final String type;
    private final double amount;
    private final String note;

    public Transaction(LocalDateTime dt, String type, double amount, String note) {
        this.dateTime = dt;
        this.type = type;
        this.amount = amount;
        this.note = note;
    }

    @Override
    public String toString() {
        return dateTime + " | " + type + " | " + amount + " | " + note;
    }
}

// ================== Account ==================
class Account {
    public enum AccountType {SAVINGS, CURRENT}

    private final String accountNumber;
    private final AccountType type;
    private double balance;
    private final List<Transaction> transactions = new ArrayList<>();

    public Account(String accountNumber, AccountType type) {
        this.accountNumber = accountNumber;
        this.type = type;
        this.balance = 0.0;
    }

    public synchronized void deposit(double amount) throws BankException {
        if (amount <= 0) throw new BankException("Amount must be positive");
        balance += amount;
        transactions.add(new Transaction(LocalDateTime.now(), "DEPOSIT", amount, "Deposit"));
    }

    public synchronized void withdraw(double amount) throws BankException {
        if (amount <= 0) throw new BankException("Amount must be positive");
        if (amount > balance) throw new BankException("Insufficient funds");
        balance -= amount;
        transactions.add(new Transaction(LocalDateTime.now(), "WITHDRAW", amount, "Withdraw"));
    }

    public synchronized void transferTo(Account to, double amount) throws BankException {
        if (to == null) throw new BankException("Target account null");
        if (amount <= 0) throw new BankException("Amount must be positive");
        if (amount > balance) throw new BankException("Insufficient funds");
        this.balance -= amount;
        to.balance += amount;
        LocalDateTime now = LocalDateTime.now();
        transactions.add(new Transaction(now, "TRANSFER_OUT", amount, "To " + to.accountNumber));
        to.transactions.add(new Transaction(now, "TRANSFER_IN", amount, "From " + this.accountNumber));
    }

    public String getAccountNumber() { return accountNumber; }
    public AccountType getType() { return type; }
    public double getBalance() { return balance; }

    public void printMiniStatement(int n) {
        Console.println("Last " + Math.min(n, transactions.size()) + " transactions:");
        int start = Math.max(0, transactions.size() - n);
        for (int i = start; i < transactions.size(); i++) {
            Console.println(transactions.get(i).toString());
        }
    }

    public void printFullStatement() {
        if (transactions.isEmpty()) {
            Console.println("No transactions.");
            return;
        }
        for (Transaction t : transactions) Console.println(t.toString());
    }
}

// ================== Customer ==================
class Customer {
    private final String customerId;
    private final String fullName;
    private final String phone;
    private String pin;
    private final List<Account> accounts = new ArrayList<>();

    public Customer(String customerId, String fullName, String phone, String pin) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.phone = phone;
        this.pin = pin;
    }

    public void addAccount(Account acc) { accounts.add(acc); }
    public List<Account> getAccounts() { return accounts; }
    public String getCustomerId() { return customerId; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getPin() { return pin; }
    public void setPin(String newPin) { this.pin = newPin; }
}

// ================== Bank Service ==================
class BankService {
    private final Map<String, Customer> customersByPhone = new HashMap<>();
    private final Map<String, Account> accountsByNumber = new HashMap<>();
    private int customerCounter = 10000;
    private final Random rand = new Random();

    public void signUpFlow() throws BankException {
        Console.println("\n=== Create Account ===");
        String fullName = Console.readLine("Full Name: ");
        String phone = Console.readLine("Phone (10 digits): ");
        if (customersByPhone.containsKey(phone))
            throw new BankException("Phone already registered. Please login.");
        String pin = Console.readLine("Set 4-digit PIN: ");
        Console.println("Account Type");
        Console.println("1) SAVINGS");
        Console.println("2) CURRENT");
        int t = Console.readInt("Choose: ");
        Account.AccountType type = (t == 2) ? Account.AccountType.CURRENT : Account.AccountType.SAVINGS;

        Customer c = new Customer(nextCustomerId(), fullName, phone, pin);
        Account acc = new Account(nextAccountNumber(), type);
        c.addAccount(acc);
        customersByPhone.put(phone, c);
        accountsByNumber.put(acc.getAccountNumber(), acc);

        Console.println("Account created successfully!");
        Console.println("Customer ID: " + c.getCustomerId());
        Console.println("Account No.: " + acc.getAccountNumber());
        Console.println("Account Type: " + acc.getType());
        Console.println(String.format("Balance: ₹%.2f", acc.getBalance()));
    }

    public void loginFlow() throws BankException {
        Console.println("\n=== Log In ===");
        String phone = Console.readLine("Phone: ");
        String pin = Console.readLine("PIN: ");
        Customer c = customersByPhone.get(phone);
        if (c == null || !c.getPin().equals(pin))
            throw new BankException("Invalid phone or PIN.");
        Console.println("Welcome, " + c.getFullName() + "!");
        customerMenu(c);
    }

    private void customerMenu(Customer c) {
        while (true) {
            Console.println("\nYour Accounts:");
            List<Account> list = c.getAccounts();
            for (int i = 0; i < list.size(); i++) {
                Account a = list.get(i);
                Console.println((i + 1) + ") " + a.getAccountNumber() + " (" + a.getType() + ") — ₹" + String.format("%.2f", a.getBalance()));
            }
            Console.println((list.size() + 1) + ") Open New Account");
            Console.println((list.size() + 2) + ") Logout");
            int choice = Console.readInt("Choose: ");
            if (choice >= 1 && choice <= list.size()) {
                Account selected = list.get(choice - 1);
                accountMenu(c, selected);
            } else if (choice == list.size() + 1) {
                Account newAcc = new Account(nextAccountNumber(), Account.AccountType.SAVINGS);
                c.addAccount(newAcc);
                accountsByNumber.put(newAcc.getAccountNumber(), newAcc);
                Console.println("New account created: " + newAcc.getAccountNumber());
            } else {
                break;
            }
        }
    }

    private void accountMenu(Customer c, Account a) {
        while (true) {
            Console.println("\n=== Account " + a.getAccountNumber() + " (" + a.getType() + ") ===");
            Console.println("1) Balance");
            Console.println("2) Deposit");
            Console.println("3) Withdraw");
            Console.println("4) Transfer");
            Console.println("5) Mini Statement (Last 10)");
            Console.println("6) Full Statement");
            Console.println("7) Change PIN");
            Console.println("8) Back");
            int ch = Console.readInt("Choose: ");
            try {
                switch (ch) {
                    case 1:
                        Console.println(String.format("Balance: ₹%.2f", a.getBalance()));
                        break;
                    case 2:
                        double da = Console.readDouble("Amount to deposit: ");
                        a.deposit(da);
                        Console.println("Deposited. New balance: ₹" + String.format("%.2f", a.getBalance()));
                        break;
                    case 3:
                        double wa = Console.readDouble("Amount to withdraw: ");
                        a.withdraw(wa);
                        Console.println("Withdrawn. New balance: ₹" + String.format("%.2f", a.getBalance()));
                        break;
                    case 4:
                        String toAcc = Console.readLine("Target account number: ");
                        Account target = accountsByNumber.get(toAcc);
                        if (target == null) {
                            Console.println("Target account not found");
                            break;
                        }
                        double ta = Console.readDouble("Amount to transfer: ");
                        a.transferTo(target, ta);
                        Console.println("Transferred. Your new balance: ₹" + String.format("%.2f", a.getBalance()));
                        break;
                    case 5:
                        a.printMiniStatement(10);
                        break;
                    case 6:
                        a.printFullStatement();
                        break;
                    case 7:
                        String newPin = Console.readLine("Enter new 4-digit PIN: ");
                        c.setPin(newPin);
                        Console.println("PIN changed.");
                        break;
                    case 8:
                        return;
                    default:
                        Console.println("Invalid choice");
                }
            } catch (BankException e) {
                Console.println("Error: " + e.getMessage());
            }
        }
    }

    private String nextCustomerId() {
        return "C" + (++customerCounter);
    }

    private String nextAccountNumber() {
        long num = 900_000_000_000L + Math.abs(rand.nextLong()) % 100_000_000_000L;
        return String.valueOf(num);
    }
}

// ================== MAIN ==================
public class OnlineBankSystem {
    public static void main(String[] args) {
        BankService bank = new BankService();
        Console.printlnBanner("MY BANK");
        Console.println("Simple Java Console Bank Management System\n");

        while (true) {
            Console.println("Main Menu");
            Console.println("1) Sign Up (Create Account)");
            Console.println("2) Log In");
            Console.println("3) Exit");
            int choice = Console.readInt("Choose: ");
            try {
                switch (choice) {
                    case 1: bank.signUpFlow(); break;
                    case 2: bank.loginFlow(); break;
                    case 3: Console.println("Goodbye!"); System.exit(0); break;
                    default: Console.println("Invalid choice");
                }
            } catch (Exception e) {
                Console.println("Error: " + e.getMessage());
            }
        }
    }
}