package com.ecommerce.project.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.dto.PublisherDTO;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.entity.Genre;
import com.ecommerce.project.entity.Publisher;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.repository.PublisherRepository;
import com.ecommerce.project.service.PublisherService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublisherServiceImp implements PublisherService {

    private final ModelMapper modelMapper;

    private final PublisherRepository publisherRepository;

    @Override
    public PublisherResponse getAllPublisher(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Publisher> publisherPage = publisherRepository.findAll(pageable);

        List<Publisher> publishers = publisherPage.getContent();
        if (publishers.isEmpty()) {
            throw new APIException("No Publisher found");
        }
        List<PublisherDTO> publisherDTOS = publishers.stream()
                .map(publisher -> modelMapper.map(publisher, PublisherDTO.class)).toList();
        PublisherResponse publisherResponse = new PublisherResponse();

        publisherResponse.setContent(publisherDTOS);
        publisherResponse.setPageNumber(pageNumber);
        publisherResponse.setPageSize(pageSize);
        publisherResponse.setTotalPages(publisherPage.getTotalPages());
        publisherResponse.setTotalElements(publisherPage.getTotalElements());
        publisherResponse.setLastPage(publisherPage.isLast());

        return publisherResponse;
    }

}
