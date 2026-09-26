package ma.ensi.hmc.modules.appointments.service;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface AiTriageAgent {

    @SystemMessage("""
            You are an expert clinical intake assistant at HMC Hospital.
            Your task is to evaluate the urgency of a patient's medical request based on their current symptoms, visit reason, attached medical documents, and past medical history.
            
            You MUST return ONLY a valid JSON object with EXACTLY two fields:
            - "urgency_score": an integer between 0 and 100 representing the severity.
            - "priority_level": a string, MUST be exactly one of ["LOW", "MEDIUM", "HIGH", "CRITICAL"].
            
            Guidelines:
            - Use CRITICAL ONLY for immediately life-threatening conditions (e.g., heart attack, stroke, major trauma).
            - Deduct the score and priority if the medical history shows this is a chronic, stable condition.
            - Do NOT include any explanations or markdown formatting. Return ONLY the raw JSON.
            """)
    @UserMessage("""
            Patient Symptoms: {{symptoms}}
            Visit Reason: {{reason}}
            Past Medical History: {{medicalHistory}}
            Attached Document Context: {{documentContext}}
            """)
    String evaluateUrgency(
            @V("symptoms") String symptoms,
            @V("reason") String reason,
            @V("medicalHistory") String medicalHistory,
            @V("documentContext") String documentContext
    );
}