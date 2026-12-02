package bytech.co.tz.invoice_system.modules.lpos.response;

import bytech.co.tz.invoice_system.modules.lpos.entity.SupplierDetails;

public record SupplierDetailsResponse(
        String name,
        String address,
        String phone,
        String email
) {
    public static SupplierDetailsResponse from(SupplierDetails supplier) {
        return new SupplierDetailsResponse(supplier.getName(), supplier.getAddress(), supplier.getPhone(),
                supplier.getEmail());
    }
}
