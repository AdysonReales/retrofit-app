package com.gabriel.emplms.model;
import lombok.Data;
import java.util.Date;

@Data
public class Employee{
	int id;
	String name;
	String description;
	String position;
	String email;
	String imageUrl;
}
