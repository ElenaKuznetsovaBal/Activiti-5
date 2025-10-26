package Multithreading;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Bank {
    private final ConcurrentHashMap<Integer, Client> clients;
    private final List<Cashier> cashiers;
    private final ConcurrentHashMap<String, Double> exchangeRates;
    private final BlockingQueue<Transaction> transactionQueue;
    private final List<Observer> observers;
    private final ScheduledExecutorService rateUpdateExecutor;
    private final AtomicInteger transactionCounter;
    private final Random random;

    public Bank(int numCashiers) {
        this.clients = new ConcurrentHashMap<>();
        this.cashiers = new ArrayList<>();
        this.exchangeRates = new ConcurrentHashMap<>();
        this.transactionQueue = new LinkedBlockingQueue<>();
        this.observers = new CopyOnWriteArrayList<>();
        this.rateUpdateExecutor = Executors.newScheduledThreadPool(1);
        this.transactionCounter = new AtomicInteger(1);
        this.random = new Random();

        initializeExchangeRates();
        startCashiers(numCashiers);
        startRateUpdates();

        addObserver(new Log());
    }

    private void initializeExchangeRates() {
        exchangeRates.put("USD", 1.0);
        exchangeRates.put("EUR", 0.92);
        exchangeRates.put("GBP", 0.79);
        exchangeRates.put("JPY", 148.50);
        exchangeRates.put("RUB", 92.0);
    }

    private void startCashiers(int numCashiers) {
        for (int i = 1; i <= numCashiers; i++) {
            Cashier cashier = new Cashier(i, this);
            cashiers.add(cashier);
            cashier.start();
        }
    }

    private void startRateUpdates() {
        rateUpdateExecutor.scheduleAtFixedRate(() -> {
            updateExchangeRates();
        }, 0, 1, TimeUnit.SECONDS);
    }

    private void updateExchangeRates() {
        for (String currency : exchangeRates.keySet()) {
            if (!currency.equals("USD")) {
                double currentRate = exchangeRates.get(currency);
                double change = (random.nextDouble() * 0.04) - 0.02;
                double newRate = currentRate * (1 + change);
                exchangeRates.put(currency, newRate);

                notifyObservers(String.format(
                        "Exchange rate updated: %s/USD = %.4f (change: %+.2f%%)",
                        currency, newRate, change * 100));
            }
        }
    }

    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    public void notifyObservers(String message) {
        for (Observer observer : observers) {
            observer.update(message);
        }
    }

    public void addClient(Client client) {
        clients.put(client.getId(), client);
        notifyObservers("Client added: " + client);
    }

    public Client getClient(int clientId) {
        return clients.get(clientId);
    }

    public Collection<Client> getAllClients() {
        return clients.values();
    }

    public BlockingQueue<Transaction> getTransactionQueue() {
        return transactionQueue;
    }

    public void submitTransaction(Transaction transaction) {
        try {
            transactionQueue.put(transaction);
            notifyObservers("Transaction submitted to queue: " + transaction);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            notifyObservers("Failed to submit transaction: " + transaction);
        }
    }

    public void exchangeCurrency(int clientId, String fromCurrency, String toCurrency, double amount)
            throws Exception {
        Client client = getClient(clientId);
        if (client == null) {
            throw new Exception("Client not found: " + clientId);
        }

        if (!client.getCurrency().equals(fromCurrency)) {
            throw new Exception(String.format(
                    "Client %d currency mismatch: expected %s, but client has %s",
                    clientId, fromCurrency, client.getCurrency()));
        }

        Double fromRate = exchangeRates.get(fromCurrency);
        Double toRate = exchangeRates.get(toCurrency);

        if (fromRate == null || toRate == null) {
            throw new Exception("Unsupported currency: " +
                    (fromRate == null ? fromCurrency : toCurrency));
        }

        if (amount <= 0) {
            throw new Exception("Amount must be positive: " + amount);
        }

        client.lock();
        try {
            double oldBalance = client.getBalance();
            if (oldBalance < amount) {
                throw new Exception(String.format(
                        "Insufficient funds for exchange: client %d has %.2f %s, needs %.2f",
                        clientId, oldBalance, fromCurrency, amount));
            }

            double amountInUSD = amount / fromRate;
            double convertedAmount = amountInUSD * toRate;

            client.setBalance(convertedAmount);

            notifyObservers(String.format(
                    "Currency exchange successful: client %d %.2f %s -> %.2f %s (rates: %s=%.4f, %s=%.4f)",
                    clientId, amount, fromCurrency, convertedAmount, toCurrency,
                    fromCurrency, fromRate, toCurrency, toRate));

        } finally {
            client.unlock();
        }
    }

    public void transferFunds(int senderId, int receiverId, double amount) throws Exception {
        if (senderId == receiverId) {
            throw new Exception("Cannot transfer to the same client");
        }

        if (amount <= 0) {
            throw new Exception("Transfer amount must be positive: " + amount);
        }

        Client sender = getClient(senderId);
        Client receiver = getClient(receiverId);

        if (sender == null || receiver == null) {
            throw new Exception("Client not found: " + (sender == null ? senderId : receiverId));
        }

        Client firstLock = sender.getId() < receiver.getId() ? sender : receiver;
        Client secondLock = sender.getId() < receiver.getId() ? receiver : sender;

        firstLock.lock();
        secondLock.lock();

        try {
            double senderOldBalance = sender.getBalance();
            if (senderOldBalance < amount) {
                throw new Exception(String.format(
                        "Insufficient funds for transfer: sender %d has %.2f %s, needs %.2f",
                        senderId, senderOldBalance, sender.getCurrency(), amount));
            }

            double transferAmount = amount;
            double receiverOldBalance = receiver.getBalance();

            if (!sender.getCurrency().equals(receiver.getCurrency())) {
                Double senderRate = exchangeRates.get(sender.getCurrency());
                Double receiverRate = exchangeRates.get(receiver.getCurrency());

                if (senderRate == null || receiverRate == null) {
                    throw new Exception("Unsupported currency for transfer");
                }

                double amountInUSD = amount / senderRate;
                transferAmount = amountInUSD * receiverRate;
            }

            sender.setBalance(senderOldBalance - amount);
            receiver.setBalance(receiverOldBalance + transferAmount);

            notifyObservers(String.format(
                    "Transfer successful: %d (%.2f %s) -> %d (%.2f %s)",
                    senderId, amount, sender.getCurrency(),
                    receiverId, transferAmount, receiver.getCurrency()));

        } finally {
            secondLock.unlock();
            firstLock.unlock();
        }
    }

    public void submitDeposit(int clientId, double amount) {
        submitTransaction(new DepositTransaction(
                transactionCounter.getAndIncrement(), clientId, amount));
    }

    public void submitWithdraw(int clientId, double amount) {
        submitTransaction(new WithdrawTransaction(
                transactionCounter.getAndIncrement(), clientId, amount));
    }

    public void submitCurrencyExchange(int clientId, String fromCurrency,
                                       String toCurrency, double amount) {
        submitTransaction(new CurrencyExchangeTransaction(
                transactionCounter.getAndIncrement(), clientId, fromCurrency, toCurrency, amount));
    }

    public void submitTransfer(int senderId, int receiverId, double amount) {
        submitTransaction(new TransferTransaction(
                transactionCounter.getAndIncrement(), senderId, receiverId, amount));
    }

    public double getExchangeRate(String currency) {
        return exchangeRates.getOrDefault(currency, 0.0);
    }

    public Map<String, Double> getExchangeRates() {
        return new HashMap<>(exchangeRates);
    }

    public void shutdown() {
        notifyObservers("Bank shutdown initiated");

        rateUpdateExecutor.shutdown();

        for (Cashier cashier : cashiers) {
            cashier.stopCashier();
        }

        for (Cashier cashier : cashiers) {
            try {
                cashier.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        notifyObservers("Bank shutdown completed");
    }

    public void printStatus() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("BANK STATUS REPORT");
        System.out.println("=".repeat(50));

        System.out.println("\nExchange Rates:");
        exchangeRates.forEach((currency, rate) ->
                System.out.printf("  %s/USD: %.4f%n", currency, rate));

        System.out.println("\nClients:");
        clients.values().forEach(client ->
                System.out.printf("  %s%n", client));

        System.out.println("\nCashiers Performance:");
        cashiers.forEach(cashier ->
                System.out.printf("  %s: processed %d transactions%n",
                        cashier.getName(), cashier.getProcessedTransactions()));

        System.out.printf("Queued transactions: %d%n", transactionQueue.size());
        System.out.println("=".repeat(50) + "\n");
    }
}
