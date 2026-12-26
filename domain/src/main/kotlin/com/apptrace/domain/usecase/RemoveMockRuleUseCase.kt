package com.apptrace.domain.usecase

import com.apptrace.domain.repository.MockRuleRepository

/** Abstraction for deleting a [Mock Rule] by its ID. */
interface RemoveMockRuleUseCase {
    operator fun invoke(id: String)
}

class RemoveMockRuleUseCaseImpl(
    private val mockRuleRepository: MockRuleRepository,
) : RemoveMockRuleUseCase {
    override fun invoke(id: String) {
        mockRuleRepository.remove(id)
    }
}
