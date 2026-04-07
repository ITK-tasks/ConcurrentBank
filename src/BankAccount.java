
import java.util.concurrent.locks.ReentrantLock;

class BankAccount {
    private static int nextId = 1;

    private final int id;
    private int balance;

    private final ReentrantLock lock = new ReentrantLock();

    public BankAccount(int balance) {
        this.id = nextId++;
        this.balance = balance;
    }

    public int getId() {
        return id;
    }

    public void deposit(int amount) {
        balance = balance + amount;
    }

    public boolean withdraw(int amount) {
        if (balance < amount) {
            return false;
        }
        balance = balance - amount;
        return true;
    }

    public int getBalance() {
        return balance;
    }

    public ReentrantLock getLock() {
        return lock;
    }
}