#!/usr/bin/env python3
"""Make a random, non-useful Qwen3-shaped GGUF solely for CPU smoke tests.

Requires gguf and numpy; vocabulary is from the pinned llama.cpp checkout.
Never use this model for chat and never treat it as a Qwen model release.
"""
import argparse
import gguf, numpy as np
parser=argparse.ArgumentParser()
parser.add_argument('vocab', help='ggml-vocab-qwen2.gguf from pinned llama.cpp checkout')
parser.add_argument('output', help='output path (test data, do not commit)')
args=parser.parse_args()
r=gguf.GGUFReader(args.vocab)
w=gguf.GGUFWriter(args.output,'qwen3')
w.add_name('Random synthetic Qwen3 - not a trained model')
w.add_context_length(256);w.add_embedding_length(16);w.add_block_count(1);w.add_feed_forward_length(32);w.add_head_count(2);w.add_head_count_kv(2);w.add_layer_norm_rms_eps(1e-6);w.add_rope_dimension_count(8)
for k,f in r.fields.items():
 if k.startswith('tokenizer.'):
  w.add_key_value(k,f.contents(),f.types[0],f.types[1] if len(f.types)>1 else None)
rng=np.random.default_rng(123)
def t(name,shape,ones=False):
 data=np.ones(shape,dtype=np.float32) if ones else (rng.standard_normal(shape)*.02).astype(np.float32)
 w.add_tensor(name,data)
t('token_embd.weight',(151936,16));t('output_norm.weight',(16,),True)
for name in ['attn_norm','ffn_norm']:t('blk.0.'+name+'.weight',(16,),True)
for name in ['attn_q','attn_k','attn_v','attn_output']:t('blk.0.'+name+'.weight',(16,16))
for name in ['attn_q_norm','attn_k_norm']:t('blk.0.'+name+'.weight',(8,),True)
for name in ['ffn_gate','ffn_up']:t('blk.0.'+name+'.weight',(32,16))
t('blk.0.ffn_down.weight',(16,32))
w.write_header_to_file();w.write_kv_data_to_file();w.write_tensors_to_file();w.close()
