package com.visualpathit.account.utils;

import java.io.IOException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.visualpathit.account.beans.Components;

import jakarta.annotation.PreDestroy;
import net.spy.memcached.AddrUtil;
import net.spy.memcached.ConnectionFactoryBuilder;
import net.spy.memcached.FailureMode;
import net.spy.memcached.MemcachedClient;

/**
 * Small Memcached helper shared by the whole app.
 *
 * <p>It keeps one client open. On the first call it connects to the active host
 * (memcached.active.host); if that does not answer it uses the standby host. If neither
 * answers, the app keeps working from MySQL and tries to reconnect every 30 seconds.</p>
 */
@Component
public class MemcachedUtils {

    private static final Logger LOG = LoggerFactory.getLogger(MemcachedUtils.class);
    private static final long OP_TIMEOUT_MS = 1000;
    private static final long RETRY_AFTER_MS = 30_000;

    private final Components components;
    private volatile MemcachedClient client;
    private volatile String connectedTo;
    private volatile long lastFailure;

    @Autowired
    public MemcachedUtils(final Components components) {
        this.components = components;
    }

    /** Value for the key, or null on a miss or when Memcached is down. */
    public Object get(final String key) {
        MemcachedClient c = client();
        if (c == null) {
            return null;
        }
        Future<Object> f = c.asyncGet(key);
        try {
            return f.get(OP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            f.cancel(true);
            broken(e);
            return null;
        }
    }

    /** Stores the value; returns false when Memcached is down. */
    public boolean set(final String key, final int ttlSeconds, final Object value) {
        MemcachedClient c = client();
        if (c == null) {
            return false;
        }
        try {
            return c.set(key, ttlSeconds, value).get(OP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            broken(e);
            return false;
        }
    }

    public void delete(final String key) {
        MemcachedClient c = client();
        if (c != null) {
            try {
                c.delete(key).get(OP_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                broken(e);
            }
        }
    }

    /** host:port of the Memcached server in use, or null when none is reachable. */
    public String connectedTo() {
        client();
        return connectedTo;
    }

    private MemcachedClient client() {
        MemcachedClient c = client;
        if (c != null) {
            return c;
        }
        synchronized (this) {
            if (client == null && System.currentTimeMillis() - lastFailure > RETRY_AFTER_MS) {
                client = connect(components.getActiveHost(), components.getActivePort());
                if (client == null) {
                    client = connect(components.getStandByHost(), components.getStandByPort());
                }
                if (client == null) {
                    lastFailure = System.currentTimeMillis();
                    LOG.warn("Memcached is not reachable (active {}:{}, standby {}:{}); serving from MySQL",
                            components.getActiveHost(), components.getActivePort(),
                            components.getStandByHost(), components.getStandByPort());
                }
            }
            return client;
        }
    }

    private MemcachedClient connect(final String host, final String port) {
        if (host == null || host.isBlank() || port == null || port.isBlank()) {
            return null;
        }
        String address = host.trim() + ":" + port.trim();
        MemcachedClient c = null;
        try {
            c = new MemcachedClient(new ConnectionFactoryBuilder()
                    .setOpTimeout(OP_TIMEOUT_MS)
                    .setDaemon(true)
                    .setFailureMode(FailureMode.Cancel)
                    .build(), AddrUtil.getAddresses(address));
            if (c.getVersions().isEmpty()) {
                c.shutdown();
                return null;
            }
            connectedTo = address;
            LOG.info("Connected to Memcached at {}", address);
            return c;
        } catch (IOException | RuntimeException e) {
            if (c != null) {
                c.shutdown();
            }
            LOG.debug("Memcached {} not reachable: {}", address, e.toString());
            return null;
        }
    }

    private synchronized void broken(final Exception e) {
        LOG.warn("Memcached call to {} failed ({}); will reconnect", connectedTo, e.toString());
        if (client != null) {
            client.shutdown(1, TimeUnit.SECONDS);
        }
        client = null;
        connectedTo = null;
        lastFailure = System.currentTimeMillis();
    }

    @PreDestroy
    public synchronized void shutdown() {
        if (client != null) {
            client.shutdown(1, TimeUnit.SECONDS);
            client = null;
        }
    }
}
