package com.project.delivery.customer.internal.mapper;

import com.project.delivery.customer.api.dto.response.CustomerAddressResponse;
import com.project.delivery.customer.internal.entity.CustomerAddress;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CustomerAddressMapper {

    default CustomerAddressResponse toResponse(CustomerAddress address) {
        if (address == null) {
            return null;
        }

        return new CustomerAddressResponse(
                address.getId(),
                address.getContactName(),
                address.getContactPhone(),
                address.getDetailAddress(),
                address.getMapAddress(),
                address.getProvinceCode(),
                address.getLatitude(),
                address.getLongitude(),
                address.isDefault()
        );
    }

    default List<CustomerAddressResponse> toResponses(List<CustomerAddress> addresses) {
        return addresses.stream().map(this::toResponse).toList();
    }
}
