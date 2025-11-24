const emailEl = document.getElementById('email');
const passEl = document.getElementById('password');
const loginBtn = document.getElementById('loginBtn');
const demoBtn = document.getElementById('demoBtn');
const errorMsg = document.getElementById('errorMsg');

async function loginAPI(email,password){
  if(!email||!password) throw 'Enter email & password';
  return new Promise(res=>setTimeout(()=>res({user:{name:email.split('@')[0],email}}),300));
}

loginBtn.addEventListener('click',async()=>{
  errorMsg.textContent='';
  try{
    const email=emailEl.value.trim(), pass=passEl.value.trim();
    const res=await loginAPI(email,pass);
    localStorage.setItem('rdcUser',JSON.stringify(res.user));
    window.location.href='index.html';
  }catch(err){ errorMsg.textContent=err; }
});

demoBtn.addEventListener('click',()=>{ emailEl.value='demo@ruchita.com'; passEl.value='demo123'; loginBtn.click(); });
