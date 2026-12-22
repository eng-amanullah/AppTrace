package com.apptrace.domain.usecase

import com.apptrace.domain.repository.MockRuleRepository

/** Abstraction for toggling a [MockRule] enabled/disabled state. */
interface ToggleMockRuleUseCase {
    operator fun invoke(id: String)
}

class ToggleMockRuleUseCaseImpl(
    private val mockRuleRepository: MockRuleRepository,
) : ToggleMockRuleUseCase {
    override fun invoke(id: String) {
        mockRuleRepository.toggle(id)
    }
}
