package com.ecommerce.project.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.ecommerce.project.dto.DeveloperDTO;
import com.ecommerce.project.dto.DeveloperResponse;
import com.ecommerce.project.dto.PublisherDTO;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.entity.Developer;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.repository.DeveloperRepository;
import com.ecommerce.project.service.DeveloperService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeveloperServiceImp implements DeveloperService {

    private final DeveloperRepository developerRepository;

    private final ModelMapper modelMapper;

    @Override
    public DeveloperResponse getAllDeveloper(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Developer> developerPage = developerRepository.findAll(pageable);

        List<Developer> developers = developerPage.getContent();
        if (developers.isEmpty()) {
            throw new APIException("No Developer found");
        }
        List<DeveloperDTO> developerDTOs = developers.stream()
                .map(publisher -> modelMapper.map(publisher, DeveloperDTO.class)).toList();
        DeveloperResponse developerResponse = new DeveloperResponse();

        developerResponse.setContent(developerDTOs);
        developerResponse.setPageNumber(pageNumber);
        developerResponse.setPageSize(pageSize);
        developerResponse.setTotalPages(developerPage.getTotalPages());
        developerResponse.setTotalElements(developerPage.getTotalElements());
        developerResponse.setLastPage(developerPage.isLast());

        return developerResponse;
    }

}
