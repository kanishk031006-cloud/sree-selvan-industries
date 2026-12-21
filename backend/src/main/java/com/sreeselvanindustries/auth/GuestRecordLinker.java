package com.sreeselvanindustries.auth;

import com.sreeselvanindustries.aiquotation.AiEnquiryEntity;
import com.sreeselvanindustries.aiquotation.AiEnquiryRepository;
import com.sreeselvanindustries.auth.AuthDtos.GuestLinkResultResponse;
import com.sreeselvanindustries.customers.CustomerAddressEntity;
import com.sreeselvanindustries.customers.CustomerAddressRepository;
import com.sreeselvanindustries.customers.CustomerEntity;
import com.sreeselvanindustries.customers.CustomerRepository;
import com.sreeselvanindustries.projects.CustomerProjectEntity;
import com.sreeselvanindustries.projects.CustomerProjectRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class GuestRecordLinker {

    private final CustomerRepository customers;
    private final CustomerAddressRepository addresses;
    private final CustomerProjectRepository projects;
    private final AiEnquiryRepository enquiries;

    public GuestRecordLinker(
            CustomerRepository customers,
            CustomerAddressRepository addresses,
            CustomerProjectRepository projects,
            AiEnquiryRepository enquiries
    ) {
        this.customers = customers;
        this.addresses = addresses;
        this.projects = projects;
        this.enquiries = enquiries;
    }

    public GuestLinkResultResponse mergeByPhone(String phone, UUID targetCustomerId) {
        List<CustomerEntity> guests = customers
                .findByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNull(phone);

        int movedEnquiries = 0;
        int movedAddresses = 0;

        for (CustomerEntity guest : guests) {
            List<AiEnquiryEntity> enqList = enquiries.findByCustomerIdOrderByCreatedAtDesc(guest.getId());
            for (AiEnquiryEntity e : enqList) {
                e.setCustomerId(targetCustomerId);
                enquiries.save(e);
                movedEnquiries++;
            }

            List<CustomerAddressEntity> addrList = addresses
                    .findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(guest.getId());
            for (CustomerAddressEntity a : addrList) {
                a.setCustomerId(targetCustomerId);
                a.setDefault(false);
                addresses.save(a);
                movedAddresses++;
            }

            List<CustomerProjectEntity> prjList = projects
                    .findByCustomerIdAndIsActiveTrueOrderByCreatedAtDesc(guest.getId());
            for (CustomerProjectEntity p : prjList) {
                p.setCustomerId(targetCustomerId);
                projects.save(p);
            }

            guest.setActive(false);
            guest.setDeletedAt(Instant.now());
            customers.save(guest);
        }

        return new GuestLinkResultResponse(guests.size(), movedEnquiries, movedAddresses);
    }
}
