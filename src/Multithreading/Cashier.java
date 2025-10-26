package Multithreading;

import java.util.concurrent.BlockingQueue;

public class Cashier extends Thread {
    private final int id;
    private final Bank bank;
    private volatile boolean active;
    private int processedTransactions;

    public Cashier(int id, Bank bank) {
        this.id = id;
        this.bank = bank;
        this.active = true;
        this.processedTransactions = 0;
        this.setName("Cashier-" + id);
    }

    @Override
    public void run() {
        bank.notifyObservers("Cashier " + id + " started");

        while (active || !bank.getTransactionQueue().isEmpty()) {
            try {
                Transaction transaction = bank.getTransactionQueue().take();
                processTransaction(transaction);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        bank.notifyObservers("Cashier " + id + " stopped. Processed: " + processedTransactions);
    }

    private void processTransaction(Transaction transaction) {
        try {
            bank.notifyObservers("Cashier " + id + " processing: " + transaction);
            transaction.process(bank);
            processedTransactions++;
            bank.notifyObservers("Cashier " + id + " completed: " + transaction);
        } catch (Exception e) {
            bank.notifyObservers("Cashier " + id + " ERROR processing " + transaction +
                    ": " + e.getMessage());
        }
    }

    public void stopCashier() {
        this.active = false;
        this.interrupt();
    }

    public int getProcessedTransactions() {
        return processedTransactions;
    }
}
