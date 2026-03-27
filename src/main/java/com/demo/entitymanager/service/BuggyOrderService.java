package com.demo.entitymanager.service;

import com.demo.entitymanager.entity.Order;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * BUGGY SERVICE — demonstrates the @PersistenceContext + manual transaction anti-pattern.
 *
 * @PersistenceContext injects a Spring-managed PROXY, not a real EntityManager.
 * The proxy does NOT guarantee that begin(), persist(), and commit() resolve
 * to the same underlying JDBC connection from the pool.
 *
 * Under concurrent load, the pool may hand out different connections for each
 * proxy call, causing: "Cannot commit when autoCommit is enabled"
 */
@Service
public class BuggyOrderService {

    private static final Logger log = LoggerFactory.getLogger(BuggyOrderService.class);

    //@PersistenceContext          // <-- PROXY, not the real EM
    private EntityManager em;

    private final MetricsStore metrics;

    public BuggyOrderService(@Qualifier("manualSharedEntityManager") EntityManager em, MetricsStore metrics) {
        this.metrics = metrics;
        this.em = em;
    }

    public String saveOrder(String product, int quantity) {
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();                              // setAutoCommit(false) on connection A
            Order order = new Order(product, quantity);
            em.persist(order);                       // proxy may resolve connection B
            tx.commit();                             // connection B still has autoCommit=true -> BOOM

            metrics.recordSuccess();
            log.info("[OK] Saved order '{}' on thread {}", product, Thread.currentThread().getName());
            return "OK";

        } catch (Exception e) {
            metrics.recordFailure(e.getMessage(), Thread.currentThread().getName());
            log.error("[FAIL] Thread={} Error={}", Thread.currentThread().getName(), e.getMessage());

            try {
                if (tx.isActive()) tx.rollback();
            } catch (Exception rollbackEx) {
                log.error("Rollback also failed: {}", rollbackEx.getMessage());
            }
            return "ERROR: " + e.getMessage();
        }
    }
}
