package com.sreeselvanindustries.customers;

import com.sreeselvanindustries.common.ApiResponse;
import com.sreeselvanindustries.common.PageResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CreateAddressRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CreateCustomerNoteRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CreateCustomerRequest;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerAddressResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerDetailResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerNoteResponse;
import com.sreeselvanindustries.customers.CustomerDtos.CustomerSummaryResponse;
import com.sreeselvanindustries.customers.CustomerDtos.GuestEnquiryRequest;
import com.sreeselvanindustries.customers.CustomerDtos.GuestEnquiryResponse;
import com.sreeselvanindustries.customers.CustomerDtos.UpdateCustomerRequest;
import com.sreeselvanindustries.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
@Tag(name = "Customers", description = "B2C/B2B customer CRM profiles, guest enquiries, addresses, and interaction notes")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping("/guest-enquiry")
    @Operation(summary = "Submit a public guest enquiry without requiring login")
    public ResponseEntity<ApiResponse<GuestEnquiryResponse>> submitGuestEnquiry(
            @Valid @RequestBody GuestEnquiryRequest request
    ) {
        GuestEnquiryResponse response = customerService.submitGuestEnquiry(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Guest enquiry submitted", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT')")
    @Operation(summary = "Search and paginate customer records")
    public ResponseEntity<ApiResponse<PageResponse<CustomerSummaryResponse>>> listCustomers(
            @RequestParam(required = false) CustomerType customerType,
            @RequestParam(required = false) Boolean isGuest,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Customers retrieved",
                customerService.listCustomers(customerType, isGuest, isActive, search, page, size)
        ));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Retrieve the authenticated customer's own profile and addresses")
    public ResponseEntity<ApiResponse<CustomerDetailResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Customer profile retrieved",
                customerService.getMyCustomerProfile(SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "Retrieve a customer profile by ID")
    public ResponseEntity<ApiResponse<CustomerDetailResponse>> getCustomer(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Customer retrieved",
                customerService.getCustomerDetail(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Create a new B2C or B2B customer profile")
    public ResponseEntity<ApiResponse<CustomerSummaryResponse>> createCustomer(
            @Valid @RequestBody CreateCustomerRequest request
    ) {
        CustomerSummaryResponse created = customerService.createCustomer(request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Customer created", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Update a customer profile")
    public ResponseEntity<ApiResponse<CustomerSummaryResponse>> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Customer updated",
                customerService.updateCustomer(id, request, SecurityUtils.requirePrincipal())
        ));
    }

    @GetMapping("/{id}/addresses")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','ACCOUNTANT','CUSTOMER')")
    @Operation(summary = "List active addresses for a customer")
    public ResponseEntity<ApiResponse<List<CustomerAddressResponse>>> listAddresses(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Addresses retrieved",
                customerService.listAddresses(id, SecurityUtils.requirePrincipal())
        ));
    }

    @PostMapping("/{id}/addresses")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Add a delivery or billing address to a customer")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> addAddress(
            @PathVariable UUID id,
            @Valid @RequestBody CreateAddressRequest request
    ) {
        CustomerAddressResponse created = customerService.addAddress(id, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Address added", created));
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER','CUSTOMER')")
    @Operation(summary = "Deactivate a customer address")
    public ResponseEntity<ApiResponse<Void>> deactivateAddress(
            @PathVariable UUID id,
            @PathVariable UUID addressId
    ) {
        customerService.deactivateAddress(id, addressId, SecurityUtils.requirePrincipal());
        return ResponseEntity.ok(ApiResponse.ok("Address removed", null));
    }

    @GetMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "List CRM interaction notes for a customer")
    public ResponseEntity<ApiResponse<List<CustomerNoteResponse>>> listNotes(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok("Customer notes retrieved", customerService.listNotes(id)));
    }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAnyRole('OWNER','ADMIN','MANAGER')")
    @Operation(summary = "Add a CRM interaction note to a customer")
    public ResponseEntity<ApiResponse<CustomerNoteResponse>> addNote(
            @PathVariable UUID id,
            @Valid @RequestBody CreateCustomerNoteRequest request
    ) {
        CustomerNoteResponse created = customerService.addNote(id, request, SecurityUtils.requirePrincipal());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Customer note added", created));
    }
}
