package Multithreading;

import java.util.concurrent.TimeUnit;

public class BankDemo {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("Starting Multithreaded Bank Simulation\n");

        Bank bank = new Bank(3);

        bank.addClient(new Client(1, 1000.0, "USD"));
        bank.addClient(new Client(2, 500.0, "EUR"));
        bank.addClient(new Client(3, 750.0, "GBP"));
        bank.addClient(new Client(4, 100000.0, "JPY"));
        bank.addClient(new Client(5, 50000.0, "RUB"));

        TimeUnit.SECONDS.sleep(2);

        bank.submitDeposit(1, 200.0);
        bank.submitWithdraw(2, 100.0);
        bank.submitTransfer(1, 2, 150.0);
        bank.submitCurrencyExchange(3, "GBP", "USD", 100.0);
        bank.submitTransfer(4, 5, 5000.0);
        bank.submitDeposit(5, 1000.0);
        bank.submitWithdraw(1, 50.0);
        bank.submitCurrencyExchange(2, "EUR", "GBP", 200.0);
        bank.submitTransfer(3, 1, 75.0);

        TimeUnit.SECONDS.sleep(3);

        bank.printStatus();

        for (int i = 0; i < 5; i++) {
            bank.submitDeposit(1 + i % 5, 50.0 + i * 10);
            bank.submitTransfer(1 + i % 5, 1 + (i + 1) % 5, 25.0 + i * 5);
        }

        TimeUnit.SECONDS.sleep(5);

        bank.printStatus();

        bank.shutdown();

        System.out.println("Bank Simulation Completed");
    }
}
