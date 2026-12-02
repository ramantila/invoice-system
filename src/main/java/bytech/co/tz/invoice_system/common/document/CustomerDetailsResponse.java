package bytech.co.tz.invoice_system.common.document;

public record CustomerDetailsResponse(
        String name,
        String phone,
        String email,
        String poBox,
        String address,
        String city,
        String tin,
        String vrn,
        String code
) {
    public static CustomerDetailsResponse from(CustomerDetails customer) {
        return new CustomerDetailsResponse(
                customer.getName(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getPoBox(),
                customer.getAddress(),
                customer.getCity(),
                customer.getTin(),
                customer.getVrn(),
                customer.getCode()
        );
    }
}
