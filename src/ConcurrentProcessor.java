import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class ConcurrentProcessor {
    private static final Logger LOG = Logger.getLogger(ConcurrentProcessor.class.getName());
    private static final int THREADS = 4;

    private final IncidentManager manager;

    public ConcurrentProcessor(IncidentManager manager) { this.manager = manager; }

    //this process multiple incoming reports at the same time
    public List<RescueIncident> processReports(List<ReportRequest> requests) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        List<Future<RescueIncident>> futures = new ArrayList<>();
        for (ReportRequest request : requests) {
            futures.add(pool.submit(() -> {
                LOG.info(Thread.currentThread().getName() + " processing report at " + request.location());
                return manager.reportIncident(request);
            }));
        }
        List<RescueIncident> created = new ArrayList<>();
        for (Future<RescueIncident> future : futures) {
            try {
                created.add(future.get());
            } catch (ExecutionException e) {
                LOG.warning("Report rejected: " + e.getCause().getMessage());
            }
        }
        shutdown(pool);
        return created;
    }

    //this calculates priorities concurrently
    public void recalculatePriorities() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        List<Callable<Void>> tasks = new ArrayList<>();
        for (RescueIncident incident : manager.getAllIncidents()) {
            tasks.add(() -> {
                manager.getCalculator().assess(incident);
                LOG.info(Thread.currentThread().getName() + " assessed " + incident.getIncidentId());
                return null;
            });
        }
        for (Future<Void> result : pool.invokeAll(tasks)) {
            try {
                result.get();
            } catch (ExecutionException e) {
                LOG.warning("Priority calculation failed: " + e.getCause().getMessage());
            }
        }
        shutdown(pool);
    }

    //this search for suitable teams for all pending incidents concurrently
    public Map<String, List<RescueTeam>> searchTeamsForPending() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        Map<String, List<RescueTeam>> results = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (RescueIncident incident : manager.getPendingIncidents()) {
            futures.add(CompletableFuture.runAsync(() -> {
                results.put(incident.getIncidentId(), manager.findSuitableTeams(incident));
                LOG.info(Thread.currentThread().getName() + " searched teams for " + incident.getIncidentId());
            }, pool));
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        shutdown(pool);
        return results;
    }

    private void shutdown(ExecutorService pool) throws InterruptedException {
        pool.shutdown();
        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}