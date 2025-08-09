package com.resume.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.resume.backend.service.ResumeService;

import java.io.IOException;

@SpringBootTest
class ResumeAiBackendApplicationTests {

	@Autowired
	private ResumeService resumeService;

	@Test
	void contextLoads() throws IOException {
	   resumeService.generateResumeResponse("I am a software engineer with 4 years of experience in full-stack development. I specialize in JavaScript, React, Node.js, and Express, with a strong understanding of REST APIs and database systems like MongoDB and MySQL. I’ve worked on several SaaS applications, including a project management tool and a recruitment portal. I'm comfortable with Docker, Git, and CI/CD pipelines. I hold a B.Tech in Computer Science and have completed certifications in AWS and Agile methodologies. I'm passionate about clean code, system design, and mentoring junior developers.");
	}

}
