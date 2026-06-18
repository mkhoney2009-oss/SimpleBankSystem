import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// 1. TRANSACTION LOG ENTRY CLASS

class Transaction {
    private final String type;
    private final double amount;
    private final String dateTime;
    private final double balanceAfter;

    public Transaction(String type, double amount, double balanceAfter) {
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;

        // Formats date and time to match requested blueprint [yyyy-MM-dd HH:mm]
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        this.dateTime = LocalDateTime.now().format(formatter);
    }

    @Override
    public String toString() {
        String sign = (type.startsWith("Deposit") || type.contains("Received")) ? "+" : "-";
        return "[" + dateTime + "] " + type + " " + sign + amount + " EGP | Balance: " + balanceAfter + " EGP";
    }
}

// ==========================================
// 2. ABSTRACT BASE BANK ACCOUNT CLASS
// ==========================================
abstract class BankAccount {
    private final String accountNumber;
    protected double balance;
    private final String accountType;
    protected final List<Transaction> statement; // Protected so subclasses can append history

    public BankAccount(String accountNumber, double initialBalance, String accountType) {
        this.accountNumber = accountNumber;
        this.balance = initialBalance;
        this.accountType = accountType;
        this.statement = new ArrayList<>();
    }

    public String getAccountNumber() { return accountNumber; }
    public double getBalance() { return balance; }
    public String getAccountType() { return accountType; }

    // Operation: Deposit
    public void deposit(double amount) {
        if (amount <= 0) {
            System.out.println("Error: Deposit amount must be greater than zero.");
            return;
        }
        balance += amount;
        statement.add(new Transaction("Deposit", amount, balance));
        System.out.println("Deposit " + amount + " EGP → Balance: " + balance + " EGP");
    }

    // Operation: Withdraw (Abstract - enforced via rules of each subclass)
    public abstract void withdraw(double amount);

    // Operation: Transfer
    public void transfer(BankAccount destination, double amount) {
        if (amount <= 0) {
            System.out.println("Error: Transfer amount must be greater than zero.");
            return;
        }
        if (destination == null) {
            System.out.println("Error: Target account number does not exist.");
            return;
        }

        // Dynamic lookahead assertion check before shifting balances
        if (!canWithdraw(amount)) {
            System.out.println("Transfer " + amount + " EGP to " + destination.getAccountNumber() + " → Balance: " + this.balance + " EGP insufficient funds");
            return;
        }

        // Complete Transfer safe routine adjustments
        this.balance -= amount;
        this.statement.add(new Transaction("Transfer to " + destination.getAccountNumber(), amount, this.balance));

        destination.balance += amount;
        destination.statement.add(new Transaction("Transfer Received from " + this.accountNumber, amount, destination.balance));

        System.out.println("Transfer " + amount + " EGP to " + destination.getAccountNumber() + " → Success!");
    }

    // Internal predictive validation abstraction hook
    protected abstract boolean canWithdraw(double amount);

    // Operation: Print Statement
    public void printStatement() {
        System.out.println("\n--- Statement ---");
        if (statement.isEmpty()) {
            System.out.println("No history logged.");
        } else {
            for (Transaction t : statement) {
                System.out.println(t);
            }
        }
    }
}

// ==========================================
// 3. SAVINGS ACCOUNT SUBCLASS
// ==========================================
class SavingsAccount extends BankAccount {
    private final double minBalance = 500.0;

    public SavingsAccount(String accountNumber, double initialBalance) {
        super(accountNumber, initialBalance, "Savings");
    }

    @Override
    public void withdraw(double amount) {
        if (amount <= 0) {
            System.out.println("Error: Withdrawal amount must be greater than zero.");
            return;
        }
        if (!canWithdraw(amount)) {
            System.out.println("Withdraw " + amount + " EGP → Error: Cannot go below minimum balance (" + minBalance + " EGP)");
            return;
        }
        balance -= amount;
        statement.add(new Transaction("Withdrawal", amount, balance));
        System.out.println("Withdraw " + amount + " EGP → Balance: " + balance + " EGP");
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return (this.balance - amount) >= minBalance;
    }
}

// ==========================================
// 4. CURRENT ACCOUNT SUBCLASS
// ==========================================
class CurrentAccount extends BankAccount {
    private final double overdraftLimit = -1000.0;

    public CurrentAccount(String accountNumber, double initialBalance) {
        super(accountNumber, initialBalance, "Current");
    }

    @Override
    public void withdraw(double amount) {
        if (amount <= 0) {
            System.out.println("Error: Withdrawal amount must be greater than zero.");
            return;
        }
        if (!canWithdraw(amount)) {
            System.out.println("Withdraw " + amount + " EGP → Error: Overdraft limit exceeded (Limit: " + overdraftLimit + " EGP)");
            return;
        }
        balance -= amount;
        statement.add(new Transaction("Withdrawal", amount, balance));
        System.out.println("Withdraw " + amount + " EGP → Balance: " + balance + " EGP");
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return (this.balance - amount) >= overdraftLimit;
    }
}

// ==========================================
// 5. CUSTOMER CLASS
// ==========================================
class Customer {
    private final String name;
    private final List<BankAccount> accounts;

    public Customer(String name) {
        this.name = name;
        this.accounts = new ArrayList<>();
    }

    public void addAccount(BankAccount account) {
        accounts.add(account);
    }

    public BankAccount getAccount(String accountNumber) {
        for (BankAccount acc : accounts) {
            if (acc.getAccountNumber().equalsIgnoreCase(accountNumber)) {
                return acc;
            }
        }
        System.out.println("Error: Account number " + accountNumber + " does not exist.");
        return null;
    }

    public String getName() { return name; }
}

// ==========================================
// 6. EXECUTION RUNTIME TEST
// ==========================================
public class SimpleBankSystem {
    public static void main(String[] args) {
        // Setup System Mock Infrastructure
        Customer customer = new Customer("Alice");
        BankAccount acc1 = new SavingsAccount("ACC-001", 2000);
        BankAccount acc2 = new CurrentAccount("ACC-002", 1000);
        customer.addAccount(acc1);
        customer.addAccount(acc2);

        // Print initial mock data wrapper profile
        System.out.println("Account: [" + acc1.getAccountNumber() + " | " + acc1.getAccountType() + " | Balance: " + acc1.getBalance() + " EGP]");

        // Step 1: Deposit 500 EGP
        acc1.deposit(500);

        // Step 2: Withdraw 2100 EGP (Fails - under 500 EGP floor threshold safety margin)
        acc1.withdraw(2100);

        // Step 3: Withdraw 1500 EGP (Passes)
        acc1.withdraw(1500);

        // Step 4: Transfer 600 EGP (Fails - insufficient valid depth)
        acc1.transfer(customer.getAccount("ACC-002"), 600);

        // Output historical accounting ledger records
        acc1.printStatement();
    }
}