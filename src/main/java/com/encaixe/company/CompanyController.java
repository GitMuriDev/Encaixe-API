package com.encaixe.company;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

// Só recebe a requisição, chama o service e devolve a resposta.
@RestController
@RequestMapping("/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@Valid @RequestBody CreateCompanyRequest request) {
        CompanyResponse response = companyService.create(request);

        // 201 Created, com o endereço da empresa criada no cabeçalho Location.
        return ResponseEntity.created(URI.create("/companies/" + response.id())).body(response);
    }

    @GetMapping
    public ResponseEntity<List<CompanyResponse>> readAll() {
        List<CompanyResponse> company = companyService.read();
        return ResponseEntity.ok(company);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CompanyResponse> update(@PathVariable Long id, @Valid @RequestBody CreateCompanyRequest request) {
        return new ResponseEntity<>(companyService.update(id, request), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public CompanyResponse findById(@PathVariable Long id) {
        return companyService.findById(id);
    }
}
