
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

class ConcurrentBank {

    private final List<BankAccount> accounts = new ArrayList<>();

    public BankAccount createAccount(int initialBalance) {
        BankAccount account = new BankAccount(initialBalance);
        accounts.add(account);
        System.out.printf("Создан аккаунт %d. %n", account.getId());
        return account;
    }

    public int getTotalBalance() {
        int total = 0;
        for (BankAccount account : accounts) {
            account.getLock().lock();
            try {
                total = total + account.getBalance();
            } finally {
                account.getLock().unlock();
            }
        }
        return total;
    }

    public void transfer(BankAccount from, BankAccount to, int amount) {
        int timeout = 50;
        int backoff = 1;
        int maxBackoff = 100;
        int count = 1;
        while (true) {
            System.out.printf("%s. Попытка №%d перевода с аккаунта № %d на аккаунт № %d. Сумма: %d. %n",
                    Thread.currentThread().getName(), count, from.getId(), to.getId(), amount);
            boolean success = tryTransferOnce(from, to, amount, timeout);
            if (success) {
                System.out.printf("%s. ПЕРЕВОД УСПЕШЕН с попытки №%d. Сумма перевода %d.%n ",
                        Thread.currentThread().getName(), count, amount);
                return;
            }
            backoff = applyBackoff(backoff, maxBackoff);
            count++;
        }
    }

    private boolean tryTransferOnce(BankAccount from, BankAccount to, int amount, int timeout) {
        boolean isLockedFrom = false;
        boolean isLockedTo = false;
        try {
            isLockedFrom = tryLock(from, timeout);
            if (!isLockedFrom) {
                System.out.printf("%s. -- Провал захвата лока аккаунта № %d. При переводе суммы %d.%n",
                        Thread.currentThread().getName(), from.getId(), amount);
                return false;
            }
            isLockedTo = tryLock(to, timeout);
            if (!isLockedTo) {
                System.out.printf("%s. -- Провал захвата лока аккаунта № %d. При переводе суммы %d.%n",
                        Thread.currentThread().getName(),  to.getId(), amount);
                return false;
            }
            return doTransfer(from, to, amount);
        } finally {
            unlockIfHeld(to, isLockedTo);
            unlockIfHeld(from, isLockedFrom);
            System.out.printf("%s. -- Перевод на сумму %d. Освободил локи.%n", Thread.currentThread().getName(), amount);
        }
    }


    private boolean tryLock(BankAccount acc, int timeout) {
        try {
            System.out.printf("%s. -- Захват лока акккаунта № %d.%n", Thread.currentThread().getName(), acc.getId());
            return acc.getLock().tryLock(timeout, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private boolean doTransfer(BankAccount from, BankAccount to, int amount) {
        if (from.withdraw(amount)) {
            to.deposit(amount);
            return true;
        }
        return false;
    }

    private void unlockIfHeld(BankAccount acc, boolean locked) {
        if (locked) {
            acc.getLock().unlock();
        }
    }

    private int applyBackoff(int backoff, int maxBackoff) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(backoff));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        int newBackoff = backoff * 2;
        return Math.min(newBackoff, maxBackoff);
    }
}