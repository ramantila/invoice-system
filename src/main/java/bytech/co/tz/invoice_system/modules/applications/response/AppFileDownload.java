package bytech.co.tz.invoice_system.modules.applications.response;

import org.springframework.core.io.Resource;

public record AppFileDownload(String fileName, long fileSize, Resource resource) {}
