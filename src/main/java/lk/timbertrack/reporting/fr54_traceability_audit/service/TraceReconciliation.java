package lk.timbertrack.reporting.fr54_traceability_audit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.businessrules.br11_transport_tolerance.TransportToleranceRule;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.TraceabilityData.Node;
import lk.timbertrack.reporting.fr54_traceability_audit.api.dto.TraceabilityData.Reconciliation;

/**
 * Permit-to-sale mass balance, the same as the frontend's utils/trace.ts reconcile(). Sawn output is shared between
 * permits by each production order's input, so an order that mixed logs from two permits is split fairly. Pure: no
 * database, so it is easy to test.
 */
public final class TraceReconciliation {

    private TraceReconciliation() {
    }

    public static List<Reconciliation> all(List<Node> nodes, BigDecimal tolerancePct) {
        Map<String, Node> byId = new HashMap<>();
        Map<String, List<String>> children = new HashMap<>();
        for (Node n : nodes) {
            byId.put(key(n.id()), n);
        }
        for (Node n : nodes) {
            for (String p : n.parents()) {
                children.computeIfAbsent(key(p), k -> new ArrayList<>()).add(key(n.id()));
            }
        }
        return nodes.stream().filter(n -> "PERMIT".equals(n.kind())).sorted(Comparator.comparing(Node::id))
                .map(p -> one(p, byId, children, tolerancePct)).toList();
    }

    private static Reconciliation one(Node permit, Map<String, Node> byId, Map<String, List<String>> children, BigDecimal tolerancePct) {
        Set<String> below = below(key(permit.id()), children);
        double felled = 0;
        double received = 0;
        double loadedOfReceived = 0;
        double inTransit = 0;
        for (String id : below) {
            Node log = byId.get(id);
            if (log == null || !"LOG".equals(log.kind())) {
                continue;
            }
            double m3 = d(log.m3());
            felled += m3;
            if (log.receivedM3() == null) {
                inTransit += m3;
            } else {
                received += d(log.receivedM3());
                loadedOfReceived += log.loadedM3() == null ? m3 : d(log.loadedM3());
            }
        }

        double sawnInput = 0;
        double output = 0;
        double sold = 0;
        for (Node order : byId.values()) {
            if (!"PRODUCTION".equals(order.kind())) {
                continue;
            }
            double total = 0;
            double mine = 0;
            for (String p : order.parents()) {
                Node log = byId.get(key(p));
                if (log == null || !"LOG".equals(log.kind())) {
                    continue;
                }
                double m3 = log.receivedM3() != null ? d(log.receivedM3()) : d(log.m3());
                total += m3;
                if (below.contains(key(p))) {
                    mine += m3;
                }
            }
            if (mine == 0 || total == 0) {
                continue;
            }
            double share = mine / total;
            sawnInput += mine;
            for (String batchId : children.getOrDefault(key(order.id()), List.of())) {
                Node batch = byId.get(batchId);
                if (batch == null || !"BATCH".equals(batch.kind())) {
                    continue;
                }
                output += d(batch.m3()) * share;
                boolean invoiced = children.getOrDefault(batchId, List.of()).stream()
                        .anyMatch(c -> byId.get(c) != null && "INVOICE".equals(byId.get(c).kind()));
                if (invoiced) {
                    sold += d(batch.m3()) * share;
                }
            }
        }

        TransportToleranceRule.Result transport = TransportToleranceRule.evaluate(r2(loadedOfReceived), r2(received), tolerancePct);
        double quota = d(permit.m3());
        String status;
        if (r2(felled).compareTo(r2(quota)) > 0) {
            status = "OVER_QUOTA";
        } else if ("FLAGGED".equals(transport.status())) {
            status = "INVESTIGATION";
        } else if (inTransit > 0) {
            status = "IN_TRANSIT";
        } else {
            status = "RECONCILED";
        }
        String site = permit.sub() == null ? "" : permit.sub().split(" · ")[0];
        return new Reconciliation(permit.id(), site, r2(quota), r2(felled), r2(received), r2(inTransit), r2(sawnInput), r2(output), r2(sold),
                r2(output - sold), r2(received - loadedOfReceived), transport.differencePct(), status);
    }

    private static Set<String> below(String start, Map<String, List<String>> children) {
        Set<String> seen = new HashSet<>();
        Deque<String> stack = new ArrayDeque<>(children.getOrDefault(start, List.of()));
        while (!stack.isEmpty()) {
            String id = stack.pop();
            if (seen.add(id)) {
                stack.addAll(children.getOrDefault(id, List.of()));
            }
        }
        return seen;
    }

    private static String key(String id) {
        return id.toUpperCase(Locale.ROOT);
    }

    private static double d(BigDecimal value) {
        return value == null ? 0 : value.doubleValue();
    }

    private static BigDecimal r2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
