package com.siemapp.service.logs;

import com.siemapp.dto.TopIpDTO;
import com.siemapp.model.LogEntry;
import com.siemapp.repository.LogRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class LogService {

    private final LogRepository logRepository;
    private static final Set<Integer> AUTH_PORTS = Set.of(22, 3389, 445);
    private static final Set<Integer> SYSTEM_PORTS = Set.of(80, 443, 8080);
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    public LogService(LogRepository logRepository) {
        this.logRepository = logRepository;
    }
    
    public List<LogEntry> getAllLogs() {
        return logRepository.findAll();
    }

    public LogEntry getLogById(Long id) {
        return logRepository.findById(id).orElse(null);
    }

    public long count() {
        return logRepository.count();
    }

    public long countBySeverity(String severity) {
        return logRepository.countBySeverity(severity);
    }

    public long countLast24h() {
        LocalDateTime from = LocalDateTime.now().minusHours(24);
        return logRepository.countByTimeAfter(from);
    }

    public long countPrevious24h() {
        LocalDateTime endPrev = LocalDateTime.now().minusHours(24);
        LocalDateTime startPrev = endPrev.minusHours(24);
        List<LogEntry> list = logRepository.findByTimeAfter(startPrev)
                .stream()
                .filter(l -> l.getTime().isBefore(endPrev))
                .collect(Collectors.toList());
        return list.size();
    }

    public long countBlockedLogs() {
        return logRepository.countBlockedLogs();
    }

    public long countUniqueIps() {
        return logRepository.countUniqueSourceIps();
    }

    public double calculateAlertRate() {
        long total = logRepository.count();
        if (total == 0) return 0.0;
        long highSeverity = logRepository.countHighSeverityLogs();
        return Math.round((highSeverity * 100.0 / total) * 10) / 10.0;
    }

    public List<String> getDistinctActions() {
        return logRepository.findDistinctActions();
    }

    public List<String> getDistinctSeverities() {
        return logRepository.findDistinctSeverities();
    }

    public List<String> getDistinctDevices() {
        return logRepository.findDistinctDeviceNames();
    }

    public List<Long> countLogsPerHour(int hours) {
        LocalDateTime from = LocalDateTime.now().minusHours(hours);
        List<LogEntry> recent = logRepository.findByTimeAfter(from);
        Map<Integer, Long> perHour = recent.stream()
                .collect(Collectors.groupingBy(l -> l.getTime().getHour(), Collectors.counting()));

        List<Long> result = new ArrayList<>();
        for (int i = hours - 1; i >= 0; i--) {
            int hour = LocalDateTime.now().minusHours(i).getHour();
            result.add(perHour.getOrDefault(hour, 0L));
        }
        return result;
    }

    public List<Long> countByType() {
        List<LogEntry> all = logRepository.findAll();
        long firewall = all.stream().filter(l -> "DROP".equalsIgnoreCase(l.getAction())).count();
        long auth = all.stream().filter(l -> AUTH_PORTS.contains(l.getPort())).count();
        long system = all.stream().filter(l -> SYSTEM_PORTS.contains(l.getPort())).count();
        long network = all.stream().filter(l -> !"DROP".equalsIgnoreCase(l.getAction()) && !AUTH_PORTS.contains(l.getPort()) && !SYSTEM_PORTS.contains(l.getPort())).count();
        long other = Math.max(0, all.size() - (int)(firewall + auth + system + network));
        return List.of(firewall, system, auth, network, other);
    }

    public Map<String, Object> getSuspiciousIPSummary() {
        Set<String> ips = new HashSet<>();
        ips.addAll(logRepository.findSuspiciousIPsHighSeverity());
        ips.addAll(logRepository.findSuspiciousIPsActions());
        ips.addAll(logRepository.findSuspiciousIPsByTraffic(
                LocalDateTime.now().minusMinutes(5),
                15
        ));

        Map<String, Object> response = new HashMap<>();
        response.put("count", ips.size());
        response.put("ips", ips);
        return response;
    }

    public List<TopIpDTO> getTopIps(int limit) {
        var page = logRepository.findTopSrcCounts(PageRequest.of(0, limit));
        List<TopIpDTO> out = new ArrayList<>();

        page.forEach(objArr -> {
            if (objArr instanceof Object[] arr) {
                String ip = (String) arr[0];
                long count = ((Number) arr[1]).longValue();
                out.add(new TopIpDTO(ip, count));
            }
        });
        return out;
    }

    public List<LogEntry> getLatestLogs(int limit) {
        return logRepository.findTop100ByOrderByTimeDesc(PageRequest.of(0, limit)).getContent();
    }

    public LogEntry save(LogEntry log) {
        LogEntry saved = logRepository.save(log);
        messagingTemplate.convertAndSend("/topic/logs", saved);
        return saved;
    }

    public Page<LogEntry> searchLogs(String q, String severity, String fromStr, String toStr, int page, int size) {
        List<LogEntry> all = logRepository.findAll();
        Stream<LogEntry> stream = all.stream();

        if (q != null && !q.isBlank()) {
            String ql = q.toLowerCase();
            stream = stream.filter(l -> (l.getSrcIP()!=null && l.getSrcIP().toLowerCase().contains(ql))
                    || (l.getDstIP()!=null && l.getDstIP().toLowerCase().contains(ql))
                    || (l.getDevice()!=null && l.getDevice().getName().toLowerCase().contains(ql)));
        }

        if (severity != null && !severity.isBlank()) {
            stream = stream.filter(l -> severity.equalsIgnoreCase(l.getSeverity()));
        }

        if (fromStr != null && !fromStr.isBlank()) {
            LocalDate from = LocalDate.parse(fromStr);
            LocalDateTime start = from.atStartOfDay();
            stream = stream.filter(l -> l.getTime().isAfter(start) || l.getTime().isEqual(start));
        }
        if (toStr != null && !toStr.isBlank()) {
            LocalDate to = LocalDate.parse(toStr);
            LocalDateTime end = to.plusDays(1).atStartOfDay();
            stream = stream.filter(l -> l.getTime().isBefore(end));
        }

        List<LogEntry> filtered = stream.sorted(Comparator.comparing(LogEntry::getTime).reversed()).collect(Collectors.toList());

        int start = page * size;
        int end = Math.min(start + size, filtered.size());
        List<LogEntry> pageContent = start <= end ? filtered.subList(start, end) : Collections.emptyList();

        return new PageImpl<>(pageContent, PageRequest.of(page, size), filtered.size());
    }

    // Advanced search with more filters
    public Page<LogEntry> searchLogsAdvanced(String q, String severity, String action, String srcIp, 
            String dstIp, String port, String device, String fromStr, String toStr, int page, int size) {
        
        List<LogEntry> all = logRepository.findAll();
        Stream<LogEntry> stream = all.stream();

        // General query filter
        if (q != null && !q.isBlank()) {
            String ql = q.toLowerCase();
            stream = stream.filter(l -> 
                (l.getSrcIP() != null && l.getSrcIP().toLowerCase().contains(ql)) ||
                (l.getDstIP() != null && l.getDstIP().toLowerCase().contains(ql)) ||
                (l.getDevice() != null && l.getDevice().getName().toLowerCase().contains(ql)) ||
                (l.getAction() != null && l.getAction().toLowerCase().contains(ql))
            );
        }

        // Severity filter
        if (severity != null && !severity.isBlank()) {
            stream = stream.filter(l -> severity.equalsIgnoreCase(l.getSeverity()));
        }

        // Action filter
        if (action != null && !action.isBlank()) {
            stream = stream.filter(l -> action.equalsIgnoreCase(l.getAction()));
        }

        // Source IP filter (supports wildcard *)
        if (srcIp != null && !srcIp.isBlank()) {
            if (srcIp.contains("*")) {
                String pattern = srcIp.replace(".", "\\.").replace("*", ".*");
                stream = stream.filter(l -> l.getSrcIP() != null && l.getSrcIP().matches(pattern));
            } else {
                stream = stream.filter(l -> srcIp.equals(l.getSrcIP()));
            }
        }

        // Destination IP filter
        if (dstIp != null && !dstIp.isBlank()) {
            if (dstIp.contains("*")) {
                String pattern = dstIp.replace(".", "\\.").replace("*", ".*");
                stream = stream.filter(l -> l.getDstIP() != null && l.getDstIP().matches(pattern));
            } else {
                stream = stream.filter(l -> dstIp.equals(l.getDstIP()));
            }
        }

        // Port filter (supports comma-separated values)
        if (port != null && !port.isBlank()) {
            Set<Integer> ports = Arrays.stream(port.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Integer::parseInt)
                    .collect(Collectors.toSet());
            stream = stream.filter(l -> l.getPort() != null && ports.contains(l.getPort()));
        }

        // Device filter
        if (device != null && !device.isBlank()) {
            String dl = device.toLowerCase();
            stream = stream.filter(l -> l.getDevice() != null && 
                    l.getDevice().getName().toLowerCase().contains(dl));
        }

        // Date range filters
        if (fromStr != null && !fromStr.isBlank()) {
            try {
                LocalDateTime from;
                if (fromStr.contains("T")) {
                    from = LocalDateTime.parse(fromStr);
                } else {
                    from = LocalDate.parse(fromStr).atStartOfDay();
                }
                stream = stream.filter(l -> l.getTime() != null && 
                        (l.getTime().isAfter(from) || l.getTime().isEqual(from)));
            } catch (Exception e) {
                // Ignore invalid date format
            }
        }

        if (toStr != null && !toStr.isBlank()) {
            try {
                LocalDateTime to;
                if (toStr.contains("T")) {
                    to = LocalDateTime.parse(toStr);
                } else {
                    to = LocalDate.parse(toStr).plusDays(1).atStartOfDay();
                }
                stream = stream.filter(l -> l.getTime() != null && l.getTime().isBefore(to));
            } catch (Exception e) {
                // Ignore invalid date format
            }
        }

        List<LogEntry> filtered = stream
                .sorted(Comparator.comparing(LogEntry::getTime).reversed())
                .collect(Collectors.toList());

        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, filtered.size());
        List<LogEntry> pageContent = startIdx <= endIdx ? filtered.subList(startIdx, endIdx) : Collections.emptyList();

        return new PageImpl<>(pageContent, PageRequest.of(page, size), filtered.size());
    }

    /**
     * Filtre les logs avec les paramètres spécifiés (pour le dashboard)
     */
    public List<LogEntry> filterLogs(String ip, String device, String severity, 
            String fromDate, String toDate, int limit) {
        
        List<LogEntry> all = logRepository.findAll();
        Stream<LogEntry> stream = all.stream();

        // Filtre par IP (source ou destination)
        if (ip != null && !ip.isBlank()) {
            String ipLower = ip.toLowerCase();
            stream = stream.filter(l -> 
                (l.getSrcIP() != null && l.getSrcIP().toLowerCase().contains(ipLower)) ||
                (l.getDstIP() != null && l.getDstIP().toLowerCase().contains(ipLower))
            );
        }

        // Filtre par device
        if (device != null && !device.isBlank()) {
            String deviceLower = device.toLowerCase();
            stream = stream.filter(l -> 
                l.getDevice() != null && l.getDevice().getName().toLowerCase().contains(deviceLower)
            );
        }

        // Filtre par sévérité
        if (severity != null && !severity.isBlank()) {
            stream = stream.filter(l -> severity.equalsIgnoreCase(l.getSeverity()));
        }

        // Filtre par date de début
        if (fromDate != null && !fromDate.isBlank()) {
            try {
                LocalDateTime from;
                if (fromDate.contains("T")) {
                    from = LocalDateTime.parse(fromDate);
                } else {
                    from = LocalDate.parse(fromDate).atStartOfDay();
                }
                stream = stream.filter(l -> l.getTime() != null && 
                        (l.getTime().isAfter(from) || l.getTime().isEqual(from)));
            } catch (Exception e) {
                // Ignorer le format de date invalide
            }
        }

        // Filtre par date de fin
        if (toDate != null && !toDate.isBlank()) {
            try {
                LocalDateTime to;
                if (toDate.contains("T")) {
                    to = LocalDateTime.parse(toDate);
                } else {
                    to = LocalDate.parse(toDate).plusDays(1).atStartOfDay();
                }
                stream = stream.filter(l -> l.getTime() != null && l.getTime().isBefore(to));
            } catch (Exception e) {
                // Ignorer le format de date invalide
            }
        }

        return stream
                .sorted(Comparator.comparing(LogEntry::getTime).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}