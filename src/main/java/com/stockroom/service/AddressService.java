package com.stockroom.service;

import com.stockroom.dto.Dtos.AddressRequest;
import com.stockroom.dto.Dtos.AddressView;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.Address;
import com.stockroom.model.AppUser;
import com.stockroom.repo.AddressRepository;
import com.stockroom.repo.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages delivery addresses owned by authenticated users.
 */
@Service
public class AddressService {

    private final AddressRepository addresses;
    private final UserRepository users;

    public AddressService(AddressRepository addresses, UserRepository users) {
        this.addresses = addresses;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AddressView> listAddresses(Long userId) {
        return addresses.findByUserId(userId).stream()
                .map(DtoMapper::toAddressView)
                .toList();
    }

    @Transactional
    public AddressView addAddress(Long userId, AddressRequest request) {
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Address address = new Address();
        address.user = user;
        address.label = request.label() != null ? request.label().trim() : null;
        address.line1 = request.line1().trim();
        address.city = request.city().trim();
        address.region = request.region() != null ? request.region().trim() : null;
        address.postalCode = request.postalCode() != null ? request.postalCode().trim() : null;
        address.country = (request.country() == null || request.country().isBlank())
                ? "India"
                : request.country().trim();

        return DtoMapper.toAddressView(addresses.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = addresses.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        addresses.delete(address);
    }
}
