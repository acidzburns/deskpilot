import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import AiPanel from './AiPanel'

describe('AiPanel', () => {
  const ai = { summary: 'HIGH network issue: VPN drops', suggestedReply: 'Hi Farah, we are on it.', provider: 'mock' }

  it('shows the suggestion and copies it into the reply box', async () => {
    const onUseReply = vi.fn()
    render(<AiPanel ai={ai} onUseReply={onUseReply} onRetriage={vi.fn()} />)

    expect(screen.getByText('HIGH network issue: VPN drops')).toBeInTheDocument()
    expect(screen.getByText('Rule-based')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Use as reply' }))
    expect(onUseReply).toHaveBeenCalledWith('Hi Farah, we are on it.')
  })

  it('says when the AI was unavailable and the rules were used instead', () => {
    render(<AiPanel ai={{ ...ai, provider: 'mock (AI unavailable)' }} onUseReply={vi.fn()} onRetriage={vi.fn()} />)
    expect(screen.getByText('Rule-based (AI was unavailable)')).toBeInTheDocument()
  })

  it('names the model when a real AI answered', () => {
    render(<AiPanel ai={{ ...ai, provider: 'llm:gemini-2.5-flash' }} onUseReply={vi.fn()} onRetriage={vi.fn()} />)
    expect(screen.getByText('llm:gemini-2.5-flash')).toBeInTheDocument()
  })
})
