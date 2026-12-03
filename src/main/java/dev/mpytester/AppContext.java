package dev.mpytester;

import dev.mpytester.board.BoardFileService;
import dev.mpytester.firmware.FirmwareCatalog;
import dev.mpytester.firmware.FirmwareDownloader;
import dev.mpytester.firmware.HttpFetcher;
import dev.mpytester.firmware.JdkHttpFetcher;
import dev.mpytester.firmware.MicroPythonOrgCatalog;
import dev.mpytester.flash.FlashService;
import dev.mpytester.platform.AppPaths;
import dev.mpytester.platform.HostPlatform;
import dev.mpytester.platform.WindowsPlatform;
import dev.mpytester.process.ProcessRunner;
import dev.mpytester.process.SystemProcessRunner;
import dev.mpytester.python.PipService;
import dev.mpytester.python.PythonLocator;
import dev.mpytester.python.VenvManager;
import dev.mpytester.serial.DeviceMonitor;
import dev.mpytester.serial.JSerialCommConnection;
import dev.mpytester.serial.JSerialCommPortScanner;
import dev.mpytester.ui.AppThreads;
import dev.mpytester.ui.viewmodel.ActivityLog;
import dev.mpytester.ui.viewmodel.BoardFilesViewModel;
import dev.mpytester.ui.viewmodel.DeviceViewModel;
import dev.mpytester.ui.viewmodel.EditorViewModel;
import dev.mpytester.ui.viewmodel.EnvironmentViewModel;
import dev.mpytester.ui.viewmodel.FirmwareViewModel;
import dev.mpytester.ui.viewmodel.PackagesViewModel;
import dev.mpytester.ui.viewmodel.ReplViewModel;

/**
 * Composition root: the single place where the object graph of the application is assembled.
 *
 * <p>Dependencies are passed through constructors (manual dependency injection). For an
 * application of this size that is simpler to read and debug than a DI framework, and it
 * keeps every class easy to instantiate in tests.
 */
public final class AppContext implements AutoCloseable {

    private final HostPlatform platform;
    private final DeviceMonitor deviceMonitor;
    private final ActivityLog activityLog;
    private final DeviceViewModel deviceViewModel;
    private final ReplViewModel replViewModel;
    private final EnvironmentViewModel environmentViewModel;
    private final FirmwareViewModel firmwareViewModel;
    private final PackagesViewModel packagesViewModel;
    private final BoardFilesViewModel boardFilesViewModel;
    private final EditorViewModel editorViewModel;

    public AppContext() {
        // Infrastructure. Porting to another OS starts by providing another HostPlatform here.
        platform = new WindowsPlatform();
        AppPaths paths = AppPaths.of(platform);
        AppThreads threads = AppThreads.forJavaFx();
        ProcessRunner processRunner = new SystemProcessRunner();
        HttpFetcher http = new JdkHttpFetcher();

        // Services
        VenvManager venvManager = new VenvManager(platform, new PythonLocator(platform, processRunner),
                processRunner, paths.venvDirectory());
        FlashService flashService = new FlashService(venvManager, processRunner);
        PipService pipService = new PipService(venvManager, processRunner);
        BoardFileService boardFileService = new BoardFileService(venvManager, processRunner);
        FirmwareCatalog catalog = new MicroPythonOrgCatalog(http);
        FirmwareDownloader downloader = new FirmwareDownloader(http, paths.firmwareCacheDirectory());
        deviceMonitor = new DeviceMonitor(new JSerialCommPortScanner());

        // View models
        activityLog = new ActivityLog(threads.ui());
        deviceViewModel = new DeviceViewModel(JSerialCommConnection::open, threads);
        replViewModel = new ReplViewModel(deviceViewModel);
        environmentViewModel = new EnvironmentViewModel(venvManager, activityLog, threads);
        firmwareViewModel = new FirmwareViewModel(catalog, downloader, flashService, deviceViewModel,
                activityLog, threads);

        packagesViewModel = new PackagesViewModel(pipService, activityLog, threads);
        boardFilesViewModel = new BoardFilesViewModel(boardFileService, deviceViewModel, activityLog, threads,
                paths.editorDirectory());
        editorViewModel = new EditorViewModel(boardFilesViewModel, paths.editorDirectory(), activityLog);

        deviceMonitor.addListener(deviceViewModel);
        // The package list can only be read once the virtual environment exists.
        environmentViewModel.stateProperty().addListener((observable, previous, current) -> {
            if (current == EnvironmentViewModel.State.READY) {
                packagesViewModel.refresh();
            }
        });
    }

    /** Starts the background activity: USB detection, environment setup and the board catalog. */
    public void start() {
        deviceMonitor.start();
        environmentViewModel.prepare();
        firmwareViewModel.loadBoards();
    }

    @Override
    public void close() {
        deviceMonitor.close();
        deviceViewModel.disconnect();
    }

    public HostPlatform platform() {
        return platform;
    }

    public ActivityLog activityLog() {
        return activityLog;
    }

    public DeviceViewModel deviceViewModel() {
        return deviceViewModel;
    }

    public ReplViewModel replViewModel() {
        return replViewModel;
    }

    public EnvironmentViewModel environmentViewModel() {
        return environmentViewModel;
    }

    public FirmwareViewModel firmwareViewModel() {
        return firmwareViewModel;
    }

    public PackagesViewModel packagesViewModel() {
        return packagesViewModel;
    }

    public BoardFilesViewModel boardFilesViewModel() {
        return boardFilesViewModel;
    }

    public EditorViewModel editorViewModel() {
        return editorViewModel;
    }
}
