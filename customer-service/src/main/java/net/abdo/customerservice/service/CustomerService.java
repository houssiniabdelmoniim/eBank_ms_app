package net.abdo.customerservice.service;

import net.abdo.customerservice.entities.Customer;
import net.abdo.customerservice.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

import java.util.List;

@Service
public class CustomerService {
    private CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @McpTool(description = "Get All Customers")
    public List<Customer> getAllCustomers(){
        return customerRepository.findAll();
    }

    @McpTool(description = "Find a customer by id")
    public Customer findCustomerById(@McpToolParam(description = "The customer id") Long id){
        return  customerRepository.findById(id)
                .orElseThrow(()->new RuntimeException("Customer Not found"));
    }

    @McpTool(description = "Save a new Customer")
    public Customer saveCustomer(@McpToolParam(description = "The Customer to save(name, email)") Customer customer){
        return customerRepository.save(customer);
    }
}
