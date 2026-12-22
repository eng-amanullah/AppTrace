package com.apptrace.domain.usecase

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository

/** Abstraction for creating or updating a [MockRule]. */
interface SaveMockRuleUseCase {
    operator fun invoke(rule: MockRule)
}

class SaveMockRuleUseCaseImpl(
    private val mockRuleRepository: MockRuleRepository,
) : SaveMockRuleUseCase {
    override fun invoke(rule: MockRule) {
        mockRuleRepository.add(rule)
    }
}
