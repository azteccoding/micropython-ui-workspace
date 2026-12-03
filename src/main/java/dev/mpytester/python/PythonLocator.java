package dev.mpytester.python;

import dev.mpytester.platform.HostPlatform;
import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Finds a usable system-wide Python interpreter. */
public final class PythonLocator {

    /** esptool 5.x requires Python 3.10 or newer. */
    public static final PythonVersion MINIMUM_VERSION = new PythonVersion(3, 10, 0);

    private static final Logger LOG = LoggerFactory.getLogger(PythonLocator.class);
    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(15);

    private final HostPlatform platform;
    private final ProcessRunner processRunner;

    public PythonLocator(HostPlatform platform, ProcessRunner processRunner) {
        this.platform = platform;
        this.processRunner = processRunner;
    }

    /**
     * Probes every launcher candidate of the platform and returns the first one that reports
     * a version equal to or newer than {@link #MINIMUM_VERSION}.
     */
    public Optional<PythonInstallation> locate() throws InterruptedException {
        for (List<String> candidate : platform.pythonLauncherCandidates()) {
            Optional<PythonVersion> version = probe(candidate);
            if (version.isPresent() && version.get().isAtLeast(MINIMUM_VERSION)) {
                LOG.info("Found Python {} via {}", version.get(), candidate);
                return Optional.of(new PythonInstallation(candidate, version.get()));
            }
        }
        LOG.info("No suitable Python interpreter found");
        return Optional.empty();
    }

    private Optional<PythonVersion> probe(List<String> launcher) throws InterruptedException {
        List<String> command = new ArrayList<>(launcher);
        command.add("--version");
        try {
            ProcessResult result = processRunner.run(command, PROBE_TIMEOUT);
            return result.isSuccess() ? PythonVersion.parse(result.output()) : Optional.empty();
        } catch (IOException e) {
            // The executable does not exist on this machine: simply try the next candidate.
            LOG.debug("Python candidate {} is not available: {}", launcher, e.getMessage());
            return Optional.empty();
        }
    }
}
