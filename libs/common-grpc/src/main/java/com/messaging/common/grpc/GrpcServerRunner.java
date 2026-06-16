package com.messaging.common.grpc;

import java.io.IOException;
import java.util.List;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import io.grpc.BindableService;
import io.grpc.Grpc;
import io.grpc.InsecureServerCredentials;
import io.grpc.Server;
import org.springframework.context.SmartLifecycle;

/**
 * Поднимает встроенный gRPC-сервер со всеми зарегистрированными в контексте
 * {@link BindableService}-бинами. Жизненный цикл привязан к контексту Spring.
 */
public class GrpcServerRunner implements SmartLifecycle {

    private static final Logger log = System.getLogger(GrpcServerRunner.class.getName());

    private final GrpcServerProperties properties;
    private final List<BindableService> services;

    private Server server;
    private volatile boolean running;

    public GrpcServerRunner(GrpcServerProperties properties, List<BindableService> services) {
        this.properties = properties;
        this.services = services;
    }

    @Override
    public void start() {
        if (!properties.enabledOrDefault() || services.isEmpty()) {
            log.log(Level.INFO, "gRPC server disabled or no services registered — skipping start");
            return;
        }
        var builder = Grpc.newServerBuilderForPort(properties.portOrDefault(), InsecureServerCredentials.create());
        services.forEach(builder::addService);
        try {
            server = builder.build().start();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start gRPC server", e);
        }
        running = true;
        log.log(Level.INFO, "gRPC server started on port {0} with {1} service(s)",
                server.getPort(), services.size());
    }

    @Override
    public void stop() {
        if (server != null) {
            server.shutdownNow();
        }
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    /** Фактический порт (полезно при эфемерном порте в тестах). */
    public int port() {
        return server != null ? server.getPort() : properties.portOrDefault();
    }
}
