<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import PageNav from '@/components/PageNav.vue'
import * as api from '@/api/profile'
const router=useRouter(),loading=ref(true),saving=ref(false),showGender=ref(false),showDate=ref(false)
const form=reactive({realName:'',gender:'',birthDate:'',height:'',emergencyContact:''})
const genderColumns=[{text:'男',value:'MALE'},{text:'女',value:'FEMALE'},{text:'其他',value:'OTHER'}]
const digitsOnly=(value)=>String(value||'').replace(/\D/g,'').slice(0,11)
const normalizeEmergency=(event)=>{form.emergencyContact=digitsOnly(event?.target?.value??form.emergencyContact)}
const genderText=()=>genderColumns.find(x=>x.value===form.gender)?.text||''
async function load(){loading.value=true;try{Object.assign(form,await api.getProfile())}finally{loading.value=false}}
async function save(){saving.value=true;try{await api.updateProfile({...form,height:form.height?Number(form.height):null});showSuccessToast('个人资料已保存');router.back()}finally{saving.value=false}}
onMounted(load)
</script>
<template>
  <div><PageNav title="编辑个人资料" /><main class="sub-page"><van-skeleton v-if="loading" title :row="6" /><van-form v-else class="form-card" @submit="save">
    <van-field v-model="form.realName" label="真实姓名" maxlength="50" placeholder="请输入姓名" :rules="[{required:true,message:'请输入姓名'}]" />
    <van-field :model-value="genderText()" readonly is-link label="性别" placeholder="请选择" @click="showGender=true" />
    <van-field v-model="form.birthDate" type="date" label="出生日期" placeholder="请选择日期" />
    <van-field v-model="form.height" type="number" label="身高（cm）" placeholder="50～250" :rules="[{validator:v=>!v||(v>=50&&v<=250),message:'身高应为 50～250 cm'}]" />
    <van-field v-model="form.emergencyContact" type="tel" inputmode="numeric" label="紧急联系人" maxlength="20" placeholder="联系人手机号" :rules="[{validator:v=>!v||/^1[3-9]\d{9}$/.test(v),message:'请输入正确的 11 位手机号'}]" @blur="normalizeEmergency" />
    <div class="form-actions"><van-button class="primary-button" type="primary" native-type="submit" :loading="saving">保存资料</van-button></div>
  </van-form></main>
  <van-popup v-model:show="showGender" position="bottom" round><van-picker title="选择性别" :columns="genderColumns" @confirm="({selectedValues})=>{form.gender=selectedValues[0];showGender=false}" @cancel="showGender=false" /></van-popup>
  </div>
</template>
