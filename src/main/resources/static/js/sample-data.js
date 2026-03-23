/* --------------------------
   Sample Data for SIEM PRO
   -------------------------- */

// Generate sample logs data
const sampleLogs = generateSampleLogs(500);

function generateSampleLogs(count) {
    const logs = [];
    const actions = ['ALLOW', 'DENY', 'DROP'];
    const severities = ['High', 'Medium', 'Low'];
    const devices = ['Firewall-01', 'Firewall-02', 'Router-Main', 'IDS-01', 'WAF-01', 'Switch-Core'];
    const types = ['FIREWALL', 'IDS', 'AUTH', 'NETWORK', 'APPLICATION', 'SYSTEM'];
    
    const srcIps = [
        '192.168.1.100', '192.168.1.105', '192.168.2.50', '10.0.0.15', '10.0.0.25',
        '172.16.0.100', '172.16.0.150', '203.0.113.50', '198.51.100.23', '45.33.32.156'
    ];
    
    const dstIps = [
        '192.168.1.1', '192.168.1.10', '10.0.0.1', '10.0.0.5', '172.16.0.1',
        '8.8.8.8', '1.1.1.1', '208.67.222.222'
    ];
    
    const ports = [22, 80, 443, 3389, 8080, 3306, 5432, 21, 25, 53, 110, 143, 993, 995];
    
    const now = new Date();
    
    for (let i = 0; i < count; i++) {
        const randomDate = new Date(now.getTime() - Math.random() * 7 * 24 * 60 * 60 * 1000);
        
        logs.push({
            id: i + 1,
            time: randomDate.toISOString(),
            src: srcIps[Math.floor(Math.random() * srcIps.length)],
            dst: dstIps[Math.floor(Math.random() * dstIps.length)],
            port: ports[Math.floor(Math.random() * ports.length)],
            action: actions[Math.floor(Math.random() * actions.length)],
            sev: severities[Math.floor(Math.random() * severities.length)],
            device: devices[Math.floor(Math.random() * devices.length)],
            type: types[Math.floor(Math.random() * types.length)],
            message: generateLogMessage(i)
        });
    }
    
    // Sort by time descending
    logs.sort((a, b) => new Date(b.time) - new Date(a.time));
    
    return logs;
}

function generateLogMessage(index) {
    const messages = [
        'Connection attempt blocked',
        'Successful authentication',
        'Failed login attempt',
        'Port scan detected',
        'Firewall rule matched',
        'Traffic allowed',
        'Suspicious activity detected',
        'Brute force attempt',
        'SQL injection attempt blocked',
        'XSS attack prevented',
        'DDoS mitigation triggered',
        'Certificate validation failed',
        'Session timeout',
        'Access denied',
        'Packet dropped'
    ];
    return messages[index % messages.length];
}

// Sample alerts data
const sampleAlerts = [
    {
        id: 1,
        title: 'Brute Force Attack Detected',
        type: 'Brute Force',
        severity: 'High',
        time: new Date(Date.now() - 1000 * 60 * 5).toISOString(),
        source: '203.0.113.50',
        description: 'Multiple failed login attempts detected from this IP address. Over 100 attempts in the last 5 minutes targeting SSH service.',
        status: 'Active',
        assigned: 'Hajar'
    },
    {
        id: 2,
        title: 'Port Scan Activity',
        type: 'Port Scan',
        severity: 'Medium',
        time: new Date(Date.now() - 1000 * 60 * 15).toISOString(),
        source: '198.51.100.23',
        description: 'Systematic port scanning detected. The source IP is probing multiple ports on internal servers.',
        status: 'Investigating',
        assigned: 'Admin'
    },
    {
        id: 3,
        title: 'SQL Injection Attempt',
        type: 'Unauthorized Access',
        severity: 'High',
        time: new Date(Date.now() - 1000 * 60 * 30).toISOString(),
        source: '45.33.32.156',
        description: 'SQL injection patterns detected in HTTP requests targeting the web application login form.',
        status: 'Active',
        assigned: 'Hajar'
    },
    {
        id: 4,
        title: 'Failed SSH Authentication',
        type: 'Brute Force',
        severity: 'Low',
        time: new Date(Date.now() - 1000 * 60 * 45).toISOString(),
        source: '192.168.1.105',
        description: 'Failed SSH login attempts from internal network. May indicate compromised credentials.',
        status: 'Resolved',
        assigned: 'Admin'
    },
    {
        id: 5,
        title: 'Unusual Outbound Traffic',
        type: 'Malware',
        severity: 'Medium',
        time: new Date(Date.now() - 1000 * 60 * 60).toISOString(),
        source: '10.0.0.25',
        description: 'Unusual outbound traffic pattern detected. Possible data exfiltration or C2 communication.',
        status: 'Active',
        assigned: 'Hajar'
    },
    {
        id: 6,
        title: 'Unauthorized Admin Access',
        type: 'Unauthorized Access',
        severity: 'High',
        time: new Date(Date.now() - 1000 * 60 * 90).toISOString(),
        source: '172.16.0.100',
        description: 'Access to admin panel detected from unauthorized IP address outside business hours.',
        status: 'Active',
        assigned: 'Manager'
    },
    {
        id: 7,
        title: 'DDoS Attack Detected',
        type: 'Port Scan',
        severity: 'High',
        time: new Date(Date.now() - 1000 * 60 * 120).toISOString(),
        source: '45.33.32.200',
        description: 'Distributed denial of service attack targeting main web server. Traffic spike of 500%.',
        status: 'Investigating',
        assigned: 'Hajar'
    },
    {
        id: 8,
        title: 'Malware Signature Detected',
        type: 'Malware',
        severity: 'High',
        time: new Date(Date.now() - 1000 * 60 * 180).toISOString(),
        source: '192.168.2.50',
        description: 'Known malware signature detected in downloaded file. Endpoint quarantined.',
        status: 'Resolved',
        assigned: 'Admin'
    },
    {
        id: 9,
        title: 'Suspicious Login Location',
        type: 'Unauthorized Access',
        severity: 'Medium',
        time: new Date(Date.now() - 1000 * 60 * 240).toISOString(),
        source: '203.0.113.100',
        description: 'User login detected from unusual geographic location. Possible account compromise.',
        status: 'Investigating',
        assigned: 'Hajar'
    },
    {
        id: 10,
        title: 'Certificate Expiry Warning',
        type: 'Malware',
        severity: 'Low',
        time: new Date(Date.now() - 1000 * 60 * 300).toISOString(),
        source: '10.0.0.1',
        description: 'SSL certificate for main domain expires in 7 days. Renewal required.',
        status: 'Active',
        assigned: 'Admin'
    }
];

// Sample notifications
const sampleNotifications = [
    {
        id: 1,
        title: 'Critical Alert',
        message: 'Brute force attack detected from 203.0.113.50',
        time: '5 min ago',
        read: false,
        type: 'alert'
    },
    {
        id: 2,
        title: 'System Update',
        message: 'Security rules updated successfully',
        time: '1 hour ago',
        read: false,
        type: 'info'
    },
    {
        id: 3,
        title: 'New Device',
        message: 'New device registered: Switch-Core-02',
        time: '2 hours ago',
        read: true,
        type: 'success'
    }
];